package de.joernott.c0depaint.core.library;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.joernott.c0de.core.value.ArrayValue;
import de.joernott.c0de.core.value.HashValue;
import de.joernott.c0de.core.value.IntegerValue;
import de.joernott.c0de.core.value.StringValue;
import de.joernott.c0de.core.value.Value;
import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.schematic.Nbt;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The functions of c0de_paint/schematics in programs (task 9.6). */
class SchematicsLibraryTest {
    @BeforeEach
    void folder() {
        Programs.SCHEMATICS.clear();
        Programs.SCHEMATICS.put("gate.nbt", gate());
        Programs.SCHEMATICS.put("keep.nbt", gate());
    }

    @AfterEach
    void empty() {
        Programs.SCHEMATICS.clear();
    }

    private static Map<String, Object> compound(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    /** A gate of Create: two casings, a shaft, a door of two halves and a sign. */
    private static byte[] gate() {
        return Nbt.write(compound(
                "DataVersion", 3955,
                "size", List.of(3, 2, 1),
                "palette",
                        List.of(
                                compound("Name", "create:andesite_casing"),
                                compound("Name", "create:shaft", "Properties", compound("axis", "x")),
                                compound(
                                        "Name",
                                        "minecraft:oak_door",
                                        "Properties",
                                        compound("half", "lower", "facing", "south")),
                                compound(
                                        "Name",
                                        "minecraft:oak_door",
                                        "Properties",
                                        compound("half", "upper", "facing", "south")),
                                compound("Name", "minecraft:oak_sign", "Properties", compound("rotation", "0"))),
                "blocks",
                        List.of(
                                compound("pos", List.of(0, 0, 0), "state", 0),
                                compound("pos", List.of(2, 0, 0), "state", 0),
                                compound("pos", List.of(0, 1, 0), "state", 1),
                                compound("pos", List.of(1, 0, 0), "state", 2),
                                compound("pos", List.of(1, 1, 0), "state", 3),
                                compound(
                                        "pos",
                                        List.of(2, 1, 0),
                                        "state",
                                        4,
                                        "nbt",
                                        compound("id", "minecraft:sign", "is_waxed", (byte) 1))),
                "entities", List.of(compound("pos", List.of(0.5, 0.5, 0.5)))));
    }

    @Test
    void schematicsBecomeCanvasesWithReplacedBlocks() {
        Map<String, Value> results = Programs.results(
                "    RESULT count INTEGER\n    RESULT entities INTEGER\n    RESULT corner STRING\n"
                        + "    RESULT axis STRING\n    RESULT data STRING\n",
                """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                VARIABLE swap HASH STRING
                VARIABLE p STRUCT c0de_paint/cpaint/POINT
                VARIABLE b STRUCT c0de_paint/cpaint/BLOCK
                ASSIGN swap["create:andesite_casing"] "stripped_spruce_log" ;
                ASSIGN swap["create:shaft"] "oak_log" ;
                CALL c0de_paint/schematics/SCHEMATIC_LOAD
                    PARAMETER file "gate.nbt" ;
                    PARAMETER replace swap ;
                    RESULT result c
                    RESULT entities entities
                CALL c0de_paint/cpaint/CANVAS_COUNT
                    PARAMETER canvas c ;
                    RESULT result count
                CALL c0de_paint/cpaint/CANVAS_GET
                    PARAMETER canvas c ;
                    PARAMETER point p ;
                    RESULT result b
                ASSIGN corner b.id ;
                ASSIGN p.y 1 ;
                CALL c0de_paint/cpaint/CANVAS_GET
                    PARAMETER canvas c ;
                    PARAMETER point p ;
                    RESULT result b
                ASSIGN axis b.properties["axis"] ;
                ASSIGN p.x 2 ;
                CALL c0de_paint/cpaint/CANVAS_GET
                    PARAMETER canvas c ;
                    PARAMETER point p ;
                    RESULT result b
                ASSIGN data b.data ;
                """);
        assertEquals(new IntegerValue(6), results.get("count"));
        assertEquals(new IntegerValue(1), results.get("entities"));
        assertEquals(new StringValue("minecraft:stripped_spruce_log"), results.get("corner"));
        // The log takes the axis of the shaft
        assertEquals(new StringValue("x"), results.get("axis"));
        assertEquals(new StringValue("{is_waxed:1b}"), results.get("data"));
    }

    @Test
    void materialsAndMissingBlocksAreCounted() {
        Map<String, Value> results = Programs.results(
                "    RESULT items HASH INTEGER\n    RESULT without HASH INTEGER\n    RESULT missing HASH INTEGER\n"
                        + "    RESULT replaced HASH INTEGER\n",
                """
                VARIABLE swap HASH STRING
                CALL c0de_paint/schematics/SCHEMATIC_MATERIALS
                    PARAMETER file "keep.nbt" ;
                    RESULT result items
                    RESULT without_item without
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "gate.nbt" ;
                    RESULT result missing
                ASSIGN swap["create:andesite_casing"] "stone" ;
                ASSIGN swap["create:shaft"] "" ;
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "gate.nbt" ;
                    PARAMETER replace swap ;
                    RESULT result replaced
                """);
        // Without Minecraft every block is its own item; the server of the mod counts doors once (task 9.3)
        HashValue items = (HashValue) results.get("items");
        assertEquals(new IntegerValue(2), items.elements().get("create:andesite_casing"));
        assertEquals(new IntegerValue(2), items.elements().get("minecraft:oak_door"));
        assertEquals(0, ((HashValue) results.get("without")).elements().size());
        HashValue missing = (HashValue) results.get("missing");
        assertEquals(new IntegerValue(2), missing.elements().get("create:andesite_casing"));
        assertEquals(new IntegerValue(1), missing.elements().get("create:shaft"));
        assertEquals(0, ((HashValue) results.get("replaced")).elements().size());
    }

    @Test
    void canvasesAreExportedAndSaved() {
        Map<String, Value> results =
                Programs.results("    RESULT counts HASH INTEGER\n    RESULT names ARRAY STRING\n", """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                VARIABLE back TYPE c0de_paint/cpaint/CANVAS
                VARIABLE n INTEGER
                VARIABLE files HASH STRING
                ASSIGN files["gate_copy.litematic"] "" ;
                ASSIGN files["gate_copy.nbt"] "" ;
                ASSIGN files["gate_copy.bp"] "" ;
                CALL c0de_paint/schematics/SCHEMATIC_LOAD
                    PARAMETER file "gate.nbt" ;
                    RESULT result c
                EACH file files
                BEGIN
                    CALL c0de_paint/schematics/EXPORT_SCHEMATIC
                        PARAMETER canvas c ;
                        PARAMETER file file ;
                    CALL c0de_paint/schematics/SCHEMATIC_LOAD
                        PARAMETER file file ;
                        RESULT result back
                    CALL c0de_paint/cpaint/CANVAS_COUNT
                        PARAMETER canvas back ;
                        RESULT result n
                    ASSIGN counts[file] n ;
                END EACH
                CALL c0de_paint/cpaint/SAVE_CANVAS
                    PARAMETER canvas c ;
                    PARAMETER file "gate_copy" ;
                CALL c0de_paint/cpaint/SAVE_CANVAS
                    PARAMETER canvas c ;
                    PARAMETER file "gate_copy.canvas" ;
                    PARAMETER overwrite TRUE ;
                CALL c0de_paint/cpaint/LOAD_CANVAS
                    PARAMETER file "gate_copy" ;
                    RESULT result back
                CALL c0de_paint/cpaint/CANVAS_COUNT
                    PARAMETER canvas back ;
                    RESULT result n
                ASSIGN counts["gate_copy.canvas"] n ;
                CALL c0de_paint/schematics/SCHEMATIC_LIST
                    RESULT result names
                """);
        Map<String, Value> counts = ((HashValue) results.get("counts")).elements();
        assertEquals(4, counts.size());
        counts.forEach((file, count) -> assertEquals(new IntegerValue(6), count, file));
        assertEquals(
                List.of(
                        new StringValue("gate.nbt"),
                        new StringValue("gate_copy.bp"),
                        new StringValue("gate_copy.canvas"),
                        new StringValue("gate_copy.litematic"),
                        new StringValue("gate_copy.nbt"),
                        new StringValue("keep.nbt")),
                ((ArrayValue) results.get("names")).elements());
    }

    @Test
    void filesAreOnlyReplacedOnRequest() {
        Programs.crashes(PaintError.SCHEMATIC_EXISTS.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/schematics/SCHEMATIC_LOAD
                    PARAMETER file "gate.nbt" ;
                    RESULT result c
                CALL c0de_paint/schematics/EXPORT_SCHEMATIC
                    PARAMETER canvas c ;
                    PARAMETER file "gate.nbt" ;
                """);
        Programs.crashes(PaintError.CANVAS_EMPTY.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/schematics/EXPORT_SCHEMATIC
                    PARAMETER canvas c ;
                    PARAMETER file "empty.bp" ;
                """);
        Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/schematics/EXPORT_SCHEMATIC
                    PARAMETER canvas c ;
                    PARAMETER file "gate.schem" ;
                """);
        Programs.crashes(PaintError.SCHEMATIC_NOT_FOUND.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/cpaint/LOAD_CANVAS
                    PARAMETER file "nothing" ;
                    RESULT result c
                """);
        Programs.SCHEMATICS.put(
                "broken.canvas",
                "format: c0de_paint canvas\nversion: 1\nrows: [\"0 0 0: 3\"]\n"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        // c0de_paint/cpaint has the errors of the files as constants too
        Programs.crashes(PaintError.SCHEMATIC_INVALID.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                VARIABLE code INTEGER
                ASSIGN code c0de_paint/cpaint/SCHEMATIC_INVALID ;
                CALL c0de_paint/cpaint/LOAD_CANVAS
                    PARAMETER file "broken" ;
                    RESULT result c
                """);
    }

    @Test
    void theFolderIsListed() {
        Map<String, Value> results = Programs.results("    RESULT all ARRAY STRING\n", """
                CALL c0de_paint/schematics/SCHEMATIC_LIST
                    RESULT result all
                """);
        assertEquals(
                List.of(new StringValue("gate.nbt"), new StringValue("keep.nbt")),
                ((ArrayValue) results.get("all")).elements());
    }

    /** Names are plain file names in the folder schematics: no folders, drives or devices (task 9.13). */
    @Test
    void namesStayInTheFolder() {
        for (String name : List.of(
                "castles/keep.nbt",
                "castles\\\\keep.nbt",
                "../keep.nbt",
                "..",
                "C:keep.nbt",
                "keep.nbt:stream",
                "/keep.nbt",
                "CON.nbt",
                "nul.litematic",
                "keep.nbt.",
                " keep.nbt",
                ".keep.nbt",
                "ke*p.nbt")) {
            Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                    CALL c0de_paint/schematics/SCHEMATIC_MISSING
                        PARAMETER file "%s" ;
                    """.formatted(name));
            if (name.endsWith(".")) {
                // SAVE_CANVAS adds .canvas to "keep.canvas.", which is a plain name in the folder
                continue;
            }
            Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                    VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                    CALL c0de_paint/cpaint/SAVE_CANVAS
                        PARAMETER canvas c ;
                        PARAMETER file "%s" ;
                    """.formatted(
                            name.replace(".nbt", ".canvas").replace(".litematic", ".canvas")));
        }
        Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/schematics/EXPORT_SCHEMATIC
                    PARAMETER canvas c ;
                    PARAMETER file "plans/house.nbt" ;
                """);
        Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/cpaint/LOAD_CANVAS
                    PARAMETER file "plans\\\\house" ;
                    RESULT result c
                """);
    }

    @Test
    void errorsHaveTheirCodes() {
        Programs.crashes(PaintError.SCHEMATIC_NOT_FOUND.code(), """
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "nothing.nbt" ;
                """);
        Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "../secret.nbt" ;
                """);
        Programs.crashes(PaintError.INVALID_ARGUMENT.code(), """
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "notes.txt" ;
                """);
        Programs.SCHEMATICS.put("broken.nbt", new byte[] {1, 2, 3});
        Programs.crashes(PaintError.SCHEMATIC_INVALID.code(), """
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "broken.nbt" ;
                """);
        Programs.crashes(PaintError.SCHEMATIC_INVALID.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/schematics/SCHEMATIC_LOAD
                    PARAMETER file "gate.nbt" ;
                    PARAMETER region "tower" ;
                    RESULT result c
                """);
    }

    @Test
    void schematicsLargerThanACanvasAreRefused() {
        Programs.SCHEMATICS.put(
                "huge.nbt",
                Nbt.write(compound(
                        "DataVersion", 3955,
                        "size", List.of(300, 1, 1),
                        "palette", List.of(compound("Name", "minecraft:stone")),
                        "blocks", List.of(compound("pos", List.of(299, 0, 0), "state", 0)))));
        Programs.crashes(PaintError.SCHEMATIC_TOO_LARGE.code(), """
                VARIABLE c TYPE c0de_paint/cpaint/CANVAS
                CALL c0de_paint/schematics/SCHEMATIC_LOAD
                    PARAMETER file "huge.nbt" ;
                    RESULT result c
                """);
        // The lists work for schematics of any size
        Map<String, Value> results = Programs.results("    RESULT missing HASH INTEGER\n", """
                CALL c0de_paint/schematics/SCHEMATIC_MISSING
                    PARAMETER file "huge.nbt" ;
                    RESULT result missing
                """);
        assertEquals(0, ((HashValue) results.get("missing")).elements().size());
    }
}
