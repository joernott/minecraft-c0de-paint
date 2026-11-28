package de.joernott.c0depaint.core.schematic;

import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import de.joernott.c0depaint.core.canvas.Block;
import de.joernott.c0depaint.core.canvas.Bounds;
import de.joernott.c0depaint.core.canvas.Canvas;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Writes a canvas as a schematic (task 9.11, docs/concept.md#exporting-schematics): a {@code .litematic} of Litematica,
 * a {@code .nbt} structure of Minecraft and Create or a {@code .bp} blueprint of Axiom, chosen by the extension of the
 * name. The minimum corner of the canvas becomes 0, 0, 0; voxels that aren't set stay empty, air is written as air.
 */
public final class SchematicWriter {
    /**
     * What the file says besides the blocks, and its limit.
     *
     * @param dataVersion the data version of Minecraft that the blocks are of
     * @param author the author in the file
     * @param blockEntityType the type of the block entity of a block (e.g. "minecraft:sign" for an oak_wall_sign), or
     *     null if it isn't known
     * @param maxBytes the largest file (maxSchematicSize), so that the file can be read again
     */
    public record Info(int dataVersion, String author, Function<Block, String> blockEntityType, long maxBytes) {}

    /** The largest uncompressed data per byte of the file, as when it is read. */
    static final long UNPACKED_PER_BYTE = 64;

    private SchematicWriter() {}

    /**
     * The bytes of the file.
     *
     * @param name the checked name of the file; its extension decides the format
     * @throws PaintException CANVAS_EMPTY for an empty canvas
     */
    public static byte[] write(String name, Canvas canvas, Info info) {
        Bounds bounds = canvas.bounds();
        if (bounds == null) {
            throw new PaintException(PaintError.CANVAS_EMPTY, "The canvas is empty; there is nothing to export");
        }
        String lower = name.toLowerCase(Locale.ROOT);
        String title = title(name);
        byte[] bytes;
        if (lower.endsWith(".litematic")) {
            bytes = litematic(title, canvas, bounds, info);
        } else if (lower.endsWith(".nbt")) {
            bytes = structure(canvas, bounds, info);
        } else if (lower.endsWith(".bp")) {
            bytes = blueprint(title, canvas, bounds, info);
        } else {
            throw new IllegalArgumentException(name + " is not a .litematic, .nbt or .bp file");
        }
        if (bytes.length > info.maxBytes()) {
            throw new PaintException(
                    PaintError.SCHEMATIC_TOO_LARGE,
                    name + " would have " + bytes.length + " bytes, more than " + info.maxBytes()
                            + " (maxSchematicSize)");
        }
        return bytes;
    }

    /** Refuses data that would be too large to be read again, before it takes the memory. */
    private static void limit(long unpacked, Info info) {
        if (unpacked > Math.max(info.maxBytes(), 1024L) * UNPACKED_PER_BYTE) {
            throw new PaintException(
                    PaintError.SCHEMATIC_TOO_LARGE,
                    "The canvas is too large for a schematic of at most " + info.maxBytes()
                            + " bytes (maxSchematicSize)");
        }
    }

    /** The name of the file without folders and extension, the name of the schematic in its file. */
    static String title(String name) {
        String file = name.substring(name.lastIndexOf('/') + 1);
        int dot = file.lastIndexOf('.');
        return dot > 0 ? file.substring(0, dot) : file;
    }

    // ---------- .litematic ----------

    private static byte[] litematic(String title, Canvas canvas, Bounds bounds, Info info) {
        int sx = bounds.size(0);
        int sy = bounds.size(1);
        int sz = bounds.size(2);
        long volume = (long) sx * sy * sz;
        // Litematica keeps air as the first entry of the palette, the state of voxels that aren't set
        Palette palette = new Palette(Block.AIR);
        canvas.blocks().keySet().forEach(palette::index);
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
        long words = (volume * bits + 63) / 64;
        limit(words * 8, info);
        long[] packed = new long[(int) words];
        List<Object> blockEntities = new ArrayList<>();
        long[] blocks = {0};
        canvas.forEach((x, y, z, block) -> {
            int rx = x - bounds.min().x();
            int ry = y - bounds.min().y();
            int rz = z - bounds.min().z();
            long state = palette.index(block);
            long bit = (((long) ry * sz + rz) * sx + rx) * bits;
            int word = (int) (bit >>> 6);
            int offset = (int) (bit & 63);
            packed[word] |= state << offset;
            if (offset + bits > 64) {
                packed[word + 1] |= state >>> (64 - offset);
            }
            if (!block.isAir()) {
                blocks[0]++;
            }
            Map<String, Object> data = blockEntity(block, info);
            if (data != null) {
                data.put("x", rx);
                data.put("y", ry);
                data.put("z", rz);
                blockEntities.add(data);
            }
        });
        Map<String, Object> region = new LinkedHashMap<>();
        region.put("Position", xyz(0, 0, 0));
        region.put("Size", xyz(sx, sy, sz));
        region.put("BlockStatePalette", palette.tags());
        region.put("BlockStates", packed);
        region.put("TileEntities", blockEntities);
        region.put("Entities", List.of());
        region.put("PendingBlockTicks", List.of());
        region.put("PendingFluidTicks", List.of());
        long now = System.currentTimeMillis();
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("Name", title);
        metadata.put("Author", info.author());
        metadata.put("Description", "");
        metadata.put("RegionCount", 1);
        metadata.put("TotalVolume", (int) Math.min(Integer.MAX_VALUE, volume));
        metadata.put("TotalBlocks", (int) blocks[0]);
        metadata.put("TimeCreated", now);
        metadata.put("TimeModified", now);
        metadata.put("EnclosingSize", xyz(sx, sy, sz));
        Map<String, Object> regions = new LinkedHashMap<>();
        regions.put(title, region);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("MinecraftDataVersion", info.dataVersion());
        root.put("Version", 7);
        root.put("SubVersion", 1);
        root.put("Metadata", metadata);
        root.put("Regions", regions);
        return Nbt.write(root);
    }

    // ---------- .nbt ----------

    private static byte[] structure(Canvas canvas, Bounds bounds, Info info) {
        Palette palette = new Palette(null);
        // Sorted by y, z and x, so the file is the same for the same canvas
        TreeMap<Long, Map<String, Object>> sorted = new TreeMap<>();
        canvas.forEach((x, y, z, block) -> {
            int rx = x - bounds.min().x();
            int ry = y - bounds.min().y();
            int rz = z - bounds.min().z();
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("state", palette.index(block));
            entry.put("pos", List.of(rx, ry, rz));
            Map<String, Object> data = blockEntity(block, info);
            if (data != null) {
                entry.put("nbt", data);
            }
            sorted.put(((long) ry << 40) | ((long) rz << 20) | rx, entry);
        });
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("DataVersion", info.dataVersion());
        root.put("size", List.of(bounds.size(0), bounds.size(1), bounds.size(2)));
        root.put("palette", palette.tags());
        root.put("blocks", new ArrayList<>(sorted.values()));
        root.put("entities", List.of());
        return Nbt.write(root);
    }

    // ---------- .bp ----------

    private static final Block VOID_AIR = new Block("minecraft:void_air");

    private static byte[] blueprint(String title, Canvas canvas, Bounds bounds, Info info) {
        // The sections, each with its palette (void_air first: the voxels that aren't part of the blueprint)
        Map<Long, Palette> palettes = new TreeMap<>();
        Map<Long, int[]> sections = new HashMap<>();
        List<Object> blockEntities = new ArrayList<>();
        boolean[] air = {false};
        int[] count = {0};
        canvas.forEach((x, y, z, block) -> {
            int rx = x - bounds.min().x();
            int ry = y - bounds.min().y();
            int rz = z - bounds.min().z();
            long key = ((long) (ry >> 4) << 40) | ((long) (rz >> 4) << 20) | (rx >> 4);
            Palette palette = palettes.computeIfAbsent(key, k -> new Palette(VOID_AIR));
            int[] states = sections.computeIfAbsent(key, k -> new int[4096]);
            states[((ry & 15) << 8) | ((rz & 15) << 4) | (rx & 15)] = palette.index(block);
            if (block.isAir()) {
                air[0] = true;
            } else {
                count[0]++;
            }
            Map<String, Object> data = blockEntity(block, info);
            // Axiom keeps only block entities with their type
            if (data != null && data.containsKey("id")) {
                data.put("x", rx);
                data.put("y", ry);
                data.put("z", rz);
                blockEntities.add(data);
            }
        });
        List<Object> regions = new ArrayList<>();
        for (Map.Entry<Long, Palette> entry : palettes.entrySet()) {
            long key = entry.getKey();
            Palette palette = entry.getValue();
            int[] states = sections.get(key);
            Map<String, Object> blockStates = new LinkedHashMap<>();
            blockStates.put("palette", palette.tags());
            if (palette.size() > 1) {
                int bits = Math.max(4, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
                int perLong = 64 / bits;
                long[] data = new long[(4096 + perLong - 1) / perLong];
                for (int i = 0; i < 4096; i++) {
                    data[i / perLong] |= (long) states[i] << ((i % perLong) * bits);
                }
                blockStates.put("data", data);
            }
            Map<String, Object> region = new LinkedHashMap<>();
            region.put("X", (int) (key & 0xFFFFF));
            region.put("Y", (int) (key >>> 40));
            region.put("Z", (int) ((key >>> 20) & 0xFFFFF));
            region.put("BlockStates", blockStates);
            regions.add(region);
        }
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("Version", 2);
        header.put("Name", title);
        header.put("Author", info.author());
        header.put("Tags", List.of());
        header.put("ThumbnailYaw", 135f);
        header.put("ThumbnailPitch", 30f);
        header.put("LockedThumbnail", (byte) 0);
        header.put("BlockCount", count[0]);
        header.put("ContainsAir", (byte) (air[0] ? 1 : 0));
        Map<String, Object> blocks = new LinkedHashMap<>();
        blocks.put("DataVersion", info.dataVersion());
        blocks.put("BlockRegion", regions);
        blocks.put("BlockEntities", blockEntities);
        blocks.put("Entities", List.of());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(Schematic.AXIOM_MAGIC);
            for (byte[] part : new byte[][] {Nbt.writeUncompressed(header), thumbnail(), Nbt.write(blocks)}) {
                out.writeInt(part.length);
                out.write(part);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** A small gray picture as the thumbnail; Axiom draws a new one when the blueprint is placed and saved again. */
    static byte[] thumbnail() {
        int size = 16;
        ByteArrayOutputStream pixels = new ByteArrayOutputStream();
        for (int y = 0; y < size; y++) {
            // Filter type 0, then gray pixels
            pixels.write(0);
            for (int x = 0; x < size; x++) {
                pixels.write(0x80);
            }
        }
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream out = new DeflaterOutputStream(compressed, new Deflater(9))) {
            pixels.writeTo(out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(png)) {
            out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
            ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
            try (DataOutputStream header = new DataOutputStream(ihdr)) {
                header.writeInt(size);
                header.writeInt(size);
                // 8 bits per sample, gray, deflate, filters of PNG, not interlaced
                header.write(new byte[] {8, 0, 0, 0, 0});
            }
            chunk(out, "IHDR", ihdr.toByteArray());
            chunk(out, "IDAT", compressed.toByteArray());
            chunk(out, "IEND", new byte[0]);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return png.toByteArray();
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] name = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        out.writeInt(data.length);
        out.write(name);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }

    // ---------- common ----------

    /** The data of the block entity of a block with its type, or null for a block without data. */
    private static Map<String, Object> blockEntity(Block block, Info info) {
        if (!block.hasData()) {
            return null;
        }
        Map<String, Object> data;
        try {
            data = new LinkedHashMap<>(Nbt.parse(block.data()));
        } catch (Nbt.NbtException e) {
            throw new IllegalArgumentException("The data of " + block.id() + " is not valid: " + e.getMessage());
        }
        String type = info.blockEntityType().apply(block);
        if (type != null) {
            data.put("id", type);
        }
        return data;
    }

    private static Map<String, Object> xyz(int x, int y, int z) {
        Map<String, Object> tag = new LinkedHashMap<>();
        tag.put("x", x);
        tag.put("y", y);
        tag.put("z", z);
        return tag;
    }

    /** The block states of a file: each state once, numbered in the order of their first voxel. */
    private static final class Palette {
        private final Map<String, Integer> index = new HashMap<>();
        private final List<Object> tags = new ArrayList<>();

        Palette(Block first) {
            if (first != null) {
                index(first);
            }
        }

        int index(Block block) {
            return index.computeIfAbsent(block.state(), state -> {
                Map<String, Object> tag = new LinkedHashMap<>();
                tag.put("Name", block.id());
                if (!block.properties().isEmpty()) {
                    tag.put("Properties", new LinkedHashMap<String, Object>(block.properties()));
                }
                tags.add(tag);
                return tags.size() - 1;
            });
        }

        int size() {
            return tags.size();
        }

        List<Object> tags() {
            return tags;
        }
    }
}
