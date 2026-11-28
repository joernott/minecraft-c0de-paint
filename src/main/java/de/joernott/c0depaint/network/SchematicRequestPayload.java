package de.joernott.c0depaint.network;

import de.joernott.c0depaint.C0dePaint;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What the server asks the client of the player who runs the process (tasks 9.5, 9.11 and 9.12): to read a file of
 * {@code schematics}, to list a folder, or to write a file, whose bytes follow in {@link SchematicWritePayload}s.
 *
 * @param id the number of the request, for its answer
 * @param action {@link #READ}, {@link #LIST} or {@link #WRITE}
 * @param name the name, relative to {@code schematics}
 * @param maxBytes the largest file the server reads; for {@link #WRITE} the size of the file
 * @param overwrite for {@link #WRITE}: true to replace a file that exists
 */
public record SchematicRequestPayload(long id, int action, String name, long maxBytes, boolean overwrite)
        implements CustomPacketPayload {
    public static final int READ = 0;
    public static final int LIST = 1;
    public static final int WRITE = 2;

    public static final Type<SchematicRequestPayload> TYPE = new Type<>(C0dePaint.id("schematic_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SchematicRequestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            SchematicRequestPayload::id,
            ByteBufCodecs.VAR_INT,
            SchematicRequestPayload::action,
            ByteBufCodecs.STRING_UTF8,
            SchematicRequestPayload::name,
            ByteBufCodecs.VAR_LONG,
            SchematicRequestPayload::maxBytes,
            ByteBufCodecs.BOOL,
            SchematicRequestPayload::overwrite,
            SchematicRequestPayload::new);

    @Override
    public Type<SchematicRequestPayload> type() {
        return TYPE;
    }
}
