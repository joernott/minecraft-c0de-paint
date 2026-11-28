package de.joernott.c0depaint.core.schematic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import de.joernott.c0depaint.core.canvas.Block;
import de.joernott.c0depaint.core.canvas.Canvas;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** SNBT, writing schematics (task 9.11) and reading blueprints of Axiom (task 9.10). */
class SchematicWriterTest {
    private static final long MAX = 16 * 1024 * 1024;

    private static final SchematicWriter.Info INFO = new SchematicWriter.Info(
            3955, "tester", block -> block.id().equals("minecraft:chest") ? "minecraft:chest" : null, MAX);

    private static final Block STAIRS = Block.parse("minecraft:oak_stairs[facing=east,half=top]");
    private static final Block CHEST = Block.parse(
            "minecraft:chest[facing=north]{Items:[{Slot:0b,id:\"minecraft:stone\",count:3}],CustomName:'\"Box\"'}");

    /** A canvas that doesn't start at 0, 0, 0, with a gap, air, states and data, larger than a section of 16. */
    private static Canvas canvas() {
        Canvas canvas = new Canvas();
        for (int x = -3; x < 20; x++) {
            canvas.set(x, 5, 2, new Block("minecraft:stone"));
        }
        canvas.set(0, 6, 2, STAIRS);
        canvas.set(1, 6, 2, Block.AIR);
        canvas.set(4, 7, 3, CHEST);
        canvas.set(-3, 23, 9, new Block("minecraft:glass"));
        return canvas;
    }

    private static Map<List<Integer>, Block> voxels(Schematic schematic) {
        Map<List<Integer>, Block> voxels = new HashMap<>();
        schematic.forEach((x, y, z, block) -> voxels.put(List.of(x, y, z), block), Schematic.Upgrader.NONE);
        return voxels;
    }

    @Test
    void snbtIsReadAsMinecraftWritesIt() {
        Map<String, Object> data = Nbt.parse(
                "{Items:[{Slot:0b,id:\"minecraft:stone\",count:3}],CustomName:'{\"text\":\"a\\'b\"}',flag:true,"
                        + "s:7s,l:-5L,f:1.5f,d:2.25d,e:1.0E10,plain:4.5,word:hello,ints:[I;1,-2],longs:[L;3L],"
                        + "bytes:[B;1b,2b],empty:[],nested:{a:{}},\"quoted key\":1}");
        assertEquals(List.of(Map.of("Slot", (byte) 0, "id", "minecraft:stone", "count", 3)), data.get("Items"));
        assertEquals("{\"text\":\"a'b\"}", data.get("CustomName"));
        assertEquals((byte) 1, data.get("flag"));
        assertEquals((short) 7, data.get("s"));
        assertEquals(-5L, data.get("l"));
        assertEquals(1.5f, data.get("f"));
        assertEquals(2.25d, data.get("d"));
        assertEquals(1.0e10, data.get("e"));
        assertEquals(4.5d, data.get("plain"));
        assertEquals("hello", data.get("word"));
        assertArrayEquals(new int[] {1, -2}, (int[]) data.get("ints"));
        assertArrayEquals(new long[] {3}, (long[]) data.get("longs"));
        assertArrayEquals(new byte[] {1, 2}, (byte[]) data.get("bytes"));
        assertEquals(List.of(), data.get("empty"));
        assertEquals(1, data.get("quoted key"));
        // What Nbt writes comes back
        assertEquals(Nbt.snbt(data), Nbt.snbt(Nbt.parse(Nbt.snbt(data))));
        assertThrows(Nbt.NbtException.class, () -> Nbt.parse("{a:1"));
        assertThrows(Nbt.NbtException.class, () -> Nbt.parse("[1,2]"));
        assertThrows(Nbt.NbtException.class, () -> Nbt.parse("{a:'x}"));
    }

    @Test
    void listsWithSeveralTypesAreWrappedLikeMinecraftDoes() {
        Map<String, Object> mixed = new LinkedHashMap<>();
        mixed.put("list", List.of(1, "a", Map.of("b", 2)));
        Map<String, Object> read = Nbt.read(Nbt.write(mixed), MAX);
        assertEquals(List.of(Map.of("", 1), Map.of("", "a"), Map.of("b", 2)), read.get("list"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"out.litematic", "out.nbt", "out.bp"})
    void canvasesComeBackFromTheirSchematics(String name) {
        Canvas canvas = canvas();
        byte[] bytes = SchematicWriter.write(name, canvas, INFO);
        Schematic schematic = Schematic.read(name, bytes, MAX, null, Schematic.Upgrader.NONE);
        assertEquals(23, schematic.sizeX());
        assertEquals(19, schematic.sizeY());
        assertEquals(8, schematic.sizeZ());
        Map<List<Integer>, Block> voxels = voxels(schematic);
        // Air is written, but reading leaves it out like all air of schematics
        assertEquals(canvas.count() - 1, voxels.size());
        assertEquals(new Block("minecraft:stone"), voxels.get(List.of(0, 0, 0)));
        assertEquals(new Block("minecraft:stone"), voxels.get(List.of(22, 0, 0)));
        assertEquals(STAIRS, voxels.get(List.of(3, 1, 0)));
        assertEquals(new Block("minecraft:glass"), voxels.get(List.of(0, 18, 7)));
        Block chest = voxels.get(List.of(7, 2, 1));
        assertEquals(CHEST.state(), chest.state());
        assertEquals(Nbt.parse(CHEST.data()), Nbt.parse(chest.data()));
    }

    @Test
    void blueprintsHaveTheirParts() {
        byte[] bytes = SchematicWriter.write("castle.bp", canvas(), INFO);
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        assertEquals(Schematic.AXIOM_MAGIC, buffer.getInt());
        byte[] header = new byte[buffer.getInt()];
        buffer.get(header);
        Map<String, Object> headerTag = Nbt.read(header, MAX);
        assertEquals(2, headerTag.get("Version"));
        assertEquals("castle", headerTag.get("Name"));
        assertEquals((byte) 1, headerTag.get("ContainsAir"));
        assertEquals(26, headerTag.get("BlockCount"));
        byte[] thumbnail = new byte[buffer.getInt()];
        buffer.get(thumbnail);
        assertEquals((byte) 0x89, thumbnail[0]);
        assertEquals('P', thumbnail[1]);
        byte[] blocks = new byte[buffer.getInt()];
        buffer.get(blocks);
        assertEquals(0, buffer.remaining());
        Map<String, Object> blocksTag = Nbt.read(blocks, MAX);
        assertEquals(3955, blocksTag.get("DataVersion"));
        // The stone in two sections along x, the glass in a section above
        assertEquals(3, ((List<?>) blocksTag.get("BlockRegion")).size());
        assertEquals(1, ((List<?>) blocksTag.get("BlockEntities")).size());
    }

    /** A blueprint as Axiom 4 wrote them: version 1, structure_void as empty, negative sections, no data version. */
    @Test
    void blueprintsOfAxiomAreRead() throws IOException {
        int[] states = new int[4096];
        // Voxel 15, 14, 13 of the section -1, 0, -1 is stone; 14, 14, 13 a chest
        states[(14 << 8) | (13 << 4) | 15] = 1;
        states[(14 << 8) | (13 << 4) | 14] = 2;
        long[] data = new long[256];
        for (int i = 0; i < 4096; i++) {
            data[i / 16] |= (long) states[i] << ((i % 16) * 4);
        }
        Map<String, Object> section = new LinkedHashMap<>();
        section.put("X", -1);
        section.put("Y", 0);
        section.put("Z", -1);
        section.put(
                "BlockStates",
                Map.of(
                        "palette",
                        List.of(
                                Map.of("Name", "minecraft:structure_void"),
                                Map.of("Name", "minecraft:stone"),
                                Map.of("Name", "minecraft:chest", "Properties", Map.of("facing", "west"))),
                        "data",
                        data));
        Map<String, Object> single = new LinkedHashMap<>();
        single.put("X", 0);
        single.put("Y", 1);
        single.put("Z", 0);
        single.put("BlockStates", Map.of("palette", List.of(Map.of("Name", "minecraft:structure_void"))));
        Map<String, Object> blocks = new LinkedHashMap<>();
        blocks.put("BlockRegion", List.of(section, single));
        blocks.put("BlockEntities", List.of(Map.of("x", -2, "y", 14, "z", -3, "id", "minecraft:chest", "Lock", "key")));
        blocks.put("Entities", List.of(Map.of("id", "minecraft:pig")));
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(file)) {
            out.writeInt(Schematic.AXIOM_MAGIC);
            byte[] header = Nbt.writeUncompressed(Map.of("Version", 1L, "Name", "old"));
            out.writeInt(header.length);
            out.write(header);
            out.writeInt(0);
            byte[] body = Nbt.write(blocks);
            out.writeInt(body.length);
            out.write(body);
        }
        Schematic schematic = Schematic.read("old.bp", file.toByteArray(), MAX, null, Schematic.Upgrader.NONE);
        assertEquals("bp", schematic.format());
        assertEquals(1, schematic.entities());
        assertEquals(2, schematic.sizeX());
        assertEquals(1, schematic.sizeY());
        assertEquals(1, schematic.sizeZ());
        Map<List<Integer>, Block> voxels = voxels(schematic);
        assertEquals(
                Map.of(
                        List.of(1, 0, 0),
                        new Block("minecraft:stone"),
                        List.of(0, 0, 0),
                        Block.parse("minecraft:chest[facing=west]{Lock:\"key\"}")),
                voxels);
        assertThrows(
                IllegalArgumentException.class,
                () -> Schematic.read("bad.bp", new byte[] {1, 2, 3, 4, 5}, MAX, null, Schematic.Upgrader.NONE));
        byte[] cut = java.util.Arrays.copyOf(file.toByteArray(), 30);
        assertThrows(
                IllegalArgumentException.class,
                () -> Schematic.read("cut.bp", cut, MAX, null, Schematic.Upgrader.NONE));
    }

    @Test
    void emptyAndTooLargeCanvasesAreRefused() {
        PaintException empty =
                assertThrows(PaintException.class, () -> SchematicWriter.write("a.nbt", new Canvas(), INFO));
        assertEquals(PaintError.CANVAS_EMPTY, empty.error());
        SchematicWriter.Info small = new SchematicWriter.Info(3955, "tester", block -> null, 1024);
        Canvas noise = new Canvas();
        java.util.Random random = new java.util.Random(1);
        for (int i = 0; i < 4000; i++) {
            noise.set(random.nextInt(64), random.nextInt(64), random.nextInt(64), new Block("minecraft:stone"));
        }
        for (String name : List.of("a.nbt", "a.litematic", "a.bp")) {
            PaintException large = assertThrows(PaintException.class, () -> SchematicWriter.write(name, noise, small));
            assertEquals(PaintError.SCHEMATIC_TOO_LARGE, large.error());
        }
        assertTrue(SchematicWriter.thumbnail().length > 8);
    }
}
