package de.joernott.c0depaint.client;

import de.joernott.c0de.network.ClientReceivers;
import de.joernott.c0de.platform.Platform;
import de.joernott.c0depaint.C0dePaint;
import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import de.joernott.c0depaint.core.config.PaintConfig;
import de.joernott.c0depaint.core.schematic.SchematicFolder;
import de.joernott.c0depaint.core.schematic.SchematicNames;
import de.joernott.c0depaint.network.SchematicAnswerPayload;
import de.joernott.c0depaint.network.SchematicCancelPayload;
import de.joernott.c0depaint.network.SchematicRequestPayload;
import de.joernott.c0depaint.network.SchematicWritePayload;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/**
 * The client side of c0de_paint/schematics (task 9.5, docs/concept.md#files): reads the schematics of the folder
 * {@code schematics} of the game for the processes its player runs and sends them to the server in parts, and writes
 * the files of EXPORT_SCHEMATIC and SAVE_CANVAS there (tasks 9.11 and 9.12). Files are read and written in a thread of
 * their own; the payloads are received and sent on the client thread.
 */
public final class ClientSchematics {
    /** The largest file the client writes, the largest maxSchematicSize of a server. */
    private static final long MAX_WRITE = 64L * 1024 * 1024;

    private static final Map<Long, CompletableFuture<?>> RUNNING = new ConcurrentHashMap<>();

    /** The files to write whose parts are arriving, by request. */
    private static final Map<Long, Incoming> INCOMING = new ConcurrentHashMap<>();

    private static PaintConfig config = PaintConfig.defaults(PaintConfig.CLIENT);

    private ClientSchematics() {}

    /** A file to write, while its parts arrive. */
    private static final class Incoming {
        final SchematicRequestPayload request;
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int nextPart;

        Incoming(SchematicRequestPayload request) {
            this.request = request;
        }
    }

    /** Loads the client settings and registers the receivers. Called by the client entry points. */
    public static void init() {
        try {
            config = PaintConfig.load(Platform.INSTANCE.configDir().resolve(PaintConfig.CLIENT_FILE), PaintConfig.CLIENT);
            config.problems().forEach(C0dePaint.LOGGER::warn);
        } catch (IOException e) {
            C0dePaint.LOGGER.error("Can't read {}, using the defaults", PaintConfig.CLIENT_FILE, e);
        }
        ClientReceivers.register(SchematicRequestPayload.TYPE, ClientSchematics::receive);
        ClientReceivers.register(SchematicWritePayload.TYPE, ClientSchematics::part);
        ClientReceivers.register(SchematicCancelPayload.TYPE, payload -> {
            INCOMING.remove(payload.id());
            CompletableFuture<?> running = RUNNING.remove(payload.id());
            if (running != null) {
                running.cancel(true);
            }
        });
    }

    /** The folder {@code schematics} of the game, next to {@code config}. */
    static Path folder() {
        return Platform.INSTANCE.configDir().toAbsolutePath().getParent().resolve("schematics");
    }

    private static void receive(SchematicRequestPayload request) {
        if (request.action() == SchematicRequestPayload.WRITE) {
            receiveWrite(request);
            return;
        }
        if (!config.get(PaintConfig.ALLOW_SCHEMATICS)) {
            send(SchematicAnswerPayload.failure(
                    request.id(),
                    PaintError.SCHEMATICS_DISABLED.code(),
                    "The client of the player doesn't read schematics (allowSchematics is false)"));
            return;
        }
        Path root = folder();
        answer(
                request.id(),
                () -> request.action() == SchematicRequestPayload.LIST
                        ? SchematicFolder.list(root, request.name())
                        : SchematicFolder.read(root, request.name(), request.maxBytes()));
    }

    /** The request to write a file: its parts follow; a refused request ignores them. */
    private static void receiveWrite(SchematicRequestPayload request) {
        if (!config.get(PaintConfig.ALLOW_SCHEMATIC_WRITES)) {
            send(SchematicAnswerPayload.failure(
                    request.id(),
                    PaintError.SCHEMATICS_DISABLED.code(),
                    "The client of the player doesn't write schematics (allowSchematicWrites is false)"));
            return;
        }
        try {
            SchematicNames.any(request.name());
        } catch (IllegalArgumentException e) {
            send(SchematicAnswerPayload.failure(request.id(), PaintError.INVALID_ARGUMENT.code(), e.getMessage()));
            return;
        }
        if (request.maxBytes() < 0 || request.maxBytes() > MAX_WRITE) {
            send(SchematicAnswerPayload.failure(
                    request.id(),
                    PaintError.SCHEMATIC_TOO_LARGE.code(),
                    "The client writes files of at most " + MAX_WRITE + " bytes"));
            return;
        }
        INCOMING.put(request.id(), new Incoming(request));
    }

    private static void part(SchematicWritePayload part) {
        Incoming incoming = INCOMING.get(part.id());
        if (incoming == null) {
            return;
        }
        long id = part.id();
        if (part.index() != incoming.nextPart
                || part.index() >= part.total()
                || incoming.bytes.size() + part.data().length > incoming.request.maxBytes()) {
            INCOMING.remove(id);
            send(SchematicAnswerPayload.failure(
                    id, PaintError.SCHEMATIC_INVALID.code(), "The server sent the file in a wrong order or size"));
            return;
        }
        incoming.bytes.write(part.data(), 0, part.data().length);
        incoming.nextPart++;
        if (part.index() < part.total() - 1) {
            return;
        }
        INCOMING.remove(id);
        byte[] bytes = incoming.bytes.toByteArray();
        if (bytes.length != incoming.request.maxBytes()) {
            send(SchematicAnswerPayload.failure(
                    id, PaintError.SCHEMATIC_INVALID.code(), "The server sent fewer bytes than it announced"));
            return;
        }
        Path root = folder();
        answer(id, () -> {
            SchematicFolder.write(root, incoming.request.name(), bytes, incoming.request.overwrite());
            return new byte[0];
        });
    }

    /** Does the work in a thread of its own and sends its answer, or its error, in parts. */
    private static void answer(long id, Supplier<byte[]> work) {
        CompletableFuture<byte[]> running = CompletableFuture.supplyAsync(work);
        // Recorded first: a request that fails at once completes before whenComplete returns
        RUNNING.put(id, running);
        running.whenComplete((answer, failure) -> Minecraft.getInstance().execute(() -> {
            if (RUNNING.remove(id) == null) {
                // Cancelled by the server
                return;
            }
            if (failure != null) {
                Throwable cause = failure.getCause() != null ? failure.getCause() : failure;
                if (cause instanceof PaintException paint) {
                    send(SchematicAnswerPayload.failure(id, paint.error().code(), paint.getMessage()));
                } else if (cause instanceof IllegalArgumentException invalid) {
                    send(SchematicAnswerPayload.failure(id, PaintError.INVALID_ARGUMENT.code(), invalid.getMessage()));
                } else {
                    send(SchematicAnswerPayload.failure(
                            id, PaintError.SCHEMATIC_INVALID.code(), String.valueOf(cause.getMessage())));
                }
                return;
            }
            for (SchematicAnswerPayload part : SchematicAnswerPayload.parts(id, answer)) {
                send(part);
            }
        }));
    }

    private static void send(SchematicAnswerPayload payload) {
        Platform.INSTANCE.sendToServer(payload);
    }
}
