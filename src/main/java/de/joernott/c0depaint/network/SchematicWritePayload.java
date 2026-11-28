package de.joernott.c0depaint.network;

import de.joernott.c0depaint.C0dePaint;
import java.util.Arrays;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A part of a file that the server sends to the client to write (EXPORT_SCHEMATIC and SAVE_CANVAS, tasks 9.11 and
 * 9.12), after the {@link SchematicRequestPayload} with {@link SchematicRequestPayload#WRITE}.
 *
 * @param id the number of the request
 * @param index the number of the part, from 0
 * @param total the number of parts
 * @param data the bytes of the part
 */
public record SchematicWritePayload(long id, int index, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<SchematicWritePayload> TYPE = new Type<>(C0dePaint.id("schematic_write"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SchematicWritePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            SchematicWritePayload::id,
            ByteBufCodecs.VAR_INT,
            SchematicWritePayload::index,
            ByteBufCodecs.VAR_INT,
            SchematicWritePayload::total,
            ByteBufCodecs.BYTE_ARRAY,
            SchematicWritePayload::data,
            SchematicWritePayload::new);

    /** Splits a file into its parts, as large as the parts of the answers. */
    public static SchematicWritePayload[] parts(long id, byte[] file) {
        int size = SchematicAnswerPayload.PART_SIZE;
        int total = Math.max(1, (file.length + size - 1) / size);
        SchematicWritePayload[] parts = new SchematicWritePayload[total];
        for (int i = 0; i < total; i++) {
            int from = i * size;
            parts[i] = new SchematicWritePayload(
                    id, i, total, Arrays.copyOfRange(file, from, Math.min(file.length, from + size)));
        }
        return parts;
    }

    @Override
    public Type<SchematicWritePayload> type() {
        return TYPE;
    }
}
