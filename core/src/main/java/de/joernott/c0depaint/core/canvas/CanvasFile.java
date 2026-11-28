package de.joernott.c0depaint.core.canvas;

import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;

/**
 * The files of SAVE_CANVAS and LOAD_CANVAS (task 9.12, docs/concept.md#canvas-files): a canvas as YAML that people can
 * read and change. The blocks are a palette, the voxels rows along the x axis:
 *
 * <pre>
 * format: c0de_paint canvas
 * version: 1
 * palette:
 *   - "minecraft:stone"
 *   - "minecraft:oak_stairs[facing=east,half=bottom]"
 * rows:
 *   - "0 0 0: 0*5 1 _*2 0"
 * </pre>
 *
 * <p>A row starts at the voxel {@code x y z} and goes on along x: each entry is the number of a block of the palette or
 * {@code _} for a voxel that isn't set, {@code *n} repeats it n times. The coordinates are those of the canvas, so a
 * canvas comes back as it was saved.
 */
public final class CanvasFile {
    public static final String FORMAT = "c0de_paint canvas";
    public static final int VERSION = 1;

    private CanvasFile() {}

    /** The YAML of a canvas, in UTF-8. */
    public static byte[] write(Canvas canvas) {
        StringBuilder rows = new StringBuilder();
        Map<Block, Integer> palette = new LinkedHashMap<>();
        Bounds bounds = canvas.bounds();
        if (bounds != null) {
            Point min = bounds.min();
            Point max = bounds.max();
            for (int y = min.y(); y <= max.y(); y++) {
                for (int z = min.z(); z <= max.z(); z++) {
                    row(canvas, y, z, min.x(), max.x(), palette, rows);
                }
            }
        }
        StringBuilder text = new StringBuilder();
        text.append("# A canvas of c0de paint, saved by SAVE_CANVAS and read by LOAD_CANVAS of c0de_paint/cpaint.\n");
        text.append("# palette: the blocks, numbered from 0.\n");
        text.append("# rows: \"x y z: entries\", the voxels from x y z on along the x axis. An entry is the number\n");
        text.append("#   of a block of the palette or _ for a voxel that isn't set; *n repeats it n times.\n");
        text.append("format: ").append(FORMAT).append('\n');
        text.append("version: ").append(VERSION).append('\n');
        text.append(palette.isEmpty() ? "palette: []\n" : "palette:\n");
        for (Block block : palette.keySet()) {
            text.append("  - ");
            quote(text, block.text());
            text.append('\n');
        }
        text.append(rows.isEmpty() ? "rows: []\n" : "rows:\n").append(rows);
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** One row of voxels along x, without the voxels that aren't set at its ends; nothing for an empty row. */
    private static void row(
            Canvas canvas, int y, int z, int fromX, int toX, Map<Block, Integer> palette, StringBuilder rows) {
        int first = fromX;
        while (first <= toX && canvas.get(first, y, z) == null) {
            first++;
        }
        if (first > toX) {
            return;
        }
        int last = toX;
        while (canvas.get(last, y, z) == null) {
            last--;
        }
        rows.append("  - \"")
                .append(first)
                .append(' ')
                .append(y)
                .append(' ')
                .append(z)
                .append(':');
        int x = first;
        while (x <= last) {
            Block block = canvas.get(x, y, z);
            int run = 1;
            while (x + run <= last && java.util.Objects.equals(canvas.get(x + run, y, z), block)) {
                run++;
            }
            rows.append(' ');
            if (block == null) {
                rows.append('_');
            } else {
                rows.append(palette.computeIfAbsent(block, b -> palette.size()));
            }
            if (run > 1) {
                rows.append('*').append(run);
            }
            x += run;
        }
        rows.append("\"\n");
    }

    /** A string in double quotes of YAML. */
    private static void quote(StringBuilder text, String s) {
        text.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> text.append("\\\"");
                case '\\' -> text.append("\\\\");
                case '\n' -> text.append("\\n");
                case '\r' -> text.append("\\r");
                case '\t' -> text.append("\\t");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        text.append(String.format("\\x%02X", (int) c));
                    } else {
                        text.append(c);
                    }
                }
            }
        }
        text.append('"');
    }

    /**
     * The canvas of a file.
     *
     * @param name the name of the file, for the messages
     * @param limits the limits of canvases
     * @throws PaintException SCHEMATIC_INVALID if the file isn't a canvas file, CANVAS_LIMIT for voxels outside the
     *     limits
     */
    public static Canvas read(String name, byte[] bytes, Limits limits) {
        Object root;
        try {
            LoadSettings settings = LoadSettings.builder()
                    .setLabel(name)
                    .setCodePointLimit(Math.max(bytes.length, 1024))
                    .setMaxAliasesForCollections(50)
                    .setAllowDuplicateKeys(false)
                    .build();
            root = new Load(settings).loadFromString(new String(bytes, StandardCharsets.UTF_8));
        } catch (YamlEngineException e) {
            throw invalid(
                    name, "it isn't YAML: " + e.getMessage().lines().findFirst().orElse(""));
        }
        if (!(root instanceof Map<?, ?> file) || !FORMAT.equals(file.get("format"))) {
            throw invalid(name, "it has no format: " + FORMAT);
        }
        if (!(file.get("version") instanceof Number version) || version.intValue() < 1) {
            throw invalid(name, "it has no version");
        }
        if (version.intValue() > VERSION) {
            throw invalid(name, "its version " + version + " is newer than " + VERSION + "; update c0de paint");
        }
        List<Block> palette = new ArrayList<>();
        for (Object entry : list(file, "palette", name)) {
            if (!(entry instanceof String text)) {
                throw invalid(name, "an entry of the palette isn't a text: " + entry);
            }
            try {
                Block block = Block.parse(text.strip());
                // As everywhere in the library, an id without a namespace is one of minecraft
                palette.add(
                        block.id().contains(":")
                                ? block
                                : new Block("minecraft:" + block.id(), block.properties(), block.data()));
            } catch (IllegalArgumentException e) {
                throw invalid(name, "the block " + text + " isn't valid: " + e.getMessage());
            }
        }
        Canvas canvas = new Canvas();
        for (Object entry : list(file, "rows", name)) {
            if (!(entry instanceof String row)) {
                throw invalid(name, "a row isn't a text: " + entry);
            }
            readRow(name, row, palette, limits, canvas);
        }
        return canvas;
    }

    private static void readRow(String name, String row, List<Block> palette, Limits limits, Canvas canvas) {
        int colon = row.indexOf(':');
        String[] start =
                colon < 0 ? new String[0] : row.substring(0, colon).trim().split("\\s+");
        if (start.length != 3) {
            throw invalid(name, "the row \"" + row + "\" doesn't start with x y z:");
        }
        int x;
        int y;
        int z;
        try {
            x = Integer.parseInt(start[0]);
            y = Integer.parseInt(start[1]);
            z = Integer.parseInt(start[2]);
        } catch (NumberFormatException e) {
            throw invalid(name, "the row \"" + row + "\" doesn't start with three whole numbers");
        }
        String rest = row.substring(colon + 1).trim();
        if (rest.isEmpty()) {
            return;
        }
        for (String entry : rest.split("\\s+")) {
            int star = entry.indexOf('*');
            String what = star < 0 ? entry : entry.substring(0, star);
            int count;
            Block block;
            try {
                count = star < 0 ? 1 : Integer.parseInt(entry.substring(star + 1));
                block = what.equals("_") ? null : palette.get(Integer.parseInt(what));
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                throw invalid(
                        name,
                        "the entry " + entry + " of the row \"" + row + "\" is neither _ nor a block of the "
                                + "palette, with *n");
            }
            if (count < 1) {
                throw invalid(name, "the entry " + entry + " of the row \"" + row + "\" repeats less than once");
            }
            if (block == null) {
                // Voxels that aren't set are only skipped
                x = (int) Math.min(Integer.MAX_VALUE, (long) x + count);
                continue;
            }
            for (int i = 0; i < count; i++, x++) {
                if (!limits.contains(x, y, z)) {
                    throw limits.outside(new Point(x, y, z));
                }
                canvas.set(x, y, z, block);
            }
        }
    }

    private static List<?> list(Map<?, ?> file, String key, String name) {
        Object value = file.get(key);
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List<?> list)) {
            throw invalid(name, key + " isn't a list");
        }
        return list;
    }

    private static PaintException invalid(String name, String problem) {
        return new PaintException(PaintError.SCHEMATIC_INVALID, name + " is not a canvas file: " + problem);
    }
}
