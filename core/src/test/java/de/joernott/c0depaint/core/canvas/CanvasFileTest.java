package de.joernott.c0depaint.core.canvas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The YAML files of SAVE_CANVAS and LOAD_CANVAS (task 9.12). */
class CanvasFileTest {
    private static final Limits LIMITS = new Limits(-128, 255);

    private static Canvas read(String text) {
        return CanvasFile.read("test.canvas", text.getBytes(StandardCharsets.UTF_8), LIMITS);
    }

    @Test
    void canvasesComeBackAsTheyWereSaved() {
        Canvas canvas = new Canvas();
        for (int x = -5; x < 10; x++) {
            canvas.set(x, 0, 0, new Block("minecraft:stone"));
        }
        canvas.set(2, 0, 0, null);
        canvas.set(3, 0, 0, null);
        canvas.set(0, 1, -2, Block.parse("minecraft:oak_stairs[facing=east,half=top]"));
        canvas.set(1, 1, -2, Block.AIR);
        canvas.set(
                7,
                40,
                3,
                Block.parse(
                        "minecraft:oak_sign[rotation=4]{front_text:{messages:['\"a \\\\ \\\"b\\\"\"','\"\"','\"\"','\"\"']}}"));
        byte[] bytes = CanvasFile.write(canvas);
        String text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.contains("format: c0de_paint canvas"), text);
        assertTrue(text.contains("- \"-5 0 0: 0*7 _*2 0*6\""), text);
        Canvas back = read(text);
        assertEquals(canvas, back);
        assertEquals(canvas.get(7, 40, 3), back.get(7, 40, 3));
        assertEquals(new Canvas(), read(new String(CanvasFile.write(new Canvas()), StandardCharsets.UTF_8)));
    }

    @Test
    void handWrittenFilesAreRead() {
        Canvas canvas = read("""
                format: c0de_paint canvas
                version: 1
                palette: [stone, "minecraft:glass"]
                rows:
                  - "0 0 0: 0 1*2 _ 0"
                  - '1   2 3:1'
                """);
        assertEquals(5, canvas.count());
        assertEquals(new Block("minecraft:glass"), canvas.get(2, 0, 0));
        assertEquals(null, canvas.get(3, 0, 0));
        assertEquals(new Block("minecraft:stone"), canvas.get(4, 0, 0));
        assertEquals(new Block("minecraft:glass"), canvas.get(1, 2, 3));
    }

    @Test
    void filesThatArentCanvasesAreRefused() {
        for (String text : new String[] {
            "just text",
            "format: something else\nversion: 1\n",
            "format: c0de_paint canvas\nversion: 9\n",
            "format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"0 0: 0\"]\n",
            "format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"0 0 0: 1\"]\n",
            "format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"0 0 0: 0*0\"]\n",
            "format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"0 0 0: x\"]\n",
            "format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [[1, 2]]\n",
            "format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"0 0 0: 0\"\n",
        }) {
            PaintException e = assertThrows(PaintException.class, () -> read(text), text);
            assertEquals(PaintError.SCHEMATIC_INVALID, e.error(), text);
        }
        PaintException outside = assertThrows(
                PaintException.class,
                () -> read("format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"250 0 0: 0*10\"]\n"));
        assertEquals(PaintError.CANVAS_LIMIT, outside.error());
        // Voxels that aren't set are skipped, also far away
        assertEquals(
                1,
                read("format: c0de_paint canvas\nversion: 1\npalette: [stone]\nrows: [\"-100000 0 0: _*100000 0\"]\n")
                        .count());
    }
}
