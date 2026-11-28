package de.joernott.c0depaint.core.library;

import de.joernott.c0de.core.library.Library;
import de.joernott.c0de.core.library.NativeFunction;
import de.joernott.c0de.core.library.minecraft.MinecraftLibraryDefinition;
import de.joernott.c0de.core.value.IntegerValue;
import de.joernott.c0de.core.value.LibraryType;
import de.joernott.c0de.core.value.StructDefinition;
import de.joernott.c0de.core.value.Value;
import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import de.joernott.c0depaint.core.canvas.Canvas;
import de.joernott.c0depaint.core.canvas.CanvasFile;
import de.joernott.c0depaint.core.canvas.Limits;
import de.joernott.c0depaint.core.config.PaintConfig;
import de.joernott.c0depaint.core.schematic.SchematicNames;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The library {@code c0de_paint/cpaint} (docs/concept.md): its types, the errors as constants and its functions.
 */
public final class CpaintLibrary implements Library {
    public static final String NAME = PaintTypes.LIBRARY;

    private final Supplier<PaintConfig> config;
    private final PaintWorld world;
    private final SchematicsLibrary.Files files;

    /**
     * A library with the settings of the server, the world and the folder schematics.
     *
     * @param config the current settings
     * @param world the access to the world
     * @param files the folder of LOAD_CANVAS and SAVE_CANVAS (task 9.12)
     */
    public CpaintLibrary(Supplier<PaintConfig> config, PaintWorld world, SchematicsLibrary.Files files) {
        this.config = config;
        this.world = world;
        this.files = files;
    }

    /** A library without a world and files, e.g. for the unit tests. */
    public CpaintLibrary(Supplier<PaintConfig> config) {
        this(config, PaintWorld.NONE, SchematicsLibrary.Files.NONE);
    }

    /** The current settings. */
    public PaintConfig config() {
        return config.get();
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Map<String, StructDefinition> types() {
        return Map.of("POINT", PaintTypes.POINT, "BLOCK", PaintTypes.BLOCK);
    }

    @Override
    public Map<String, LibraryType> libraryTypes() {
        return Map.of("CANVAS", PaintTypes.CANVAS, "STYLE", PaintTypes.STYLE);
    }

    /**
     * The errors of the library as INTEGER constants with their codes, e.g. {@code c0de_paint/cpaint/CANVAS_LIMIT};
     * also those of the files, which LOAD_CANVAS and SAVE_CANVAS raise like c0de_paint/schematics (task 9.12).
     */
    @Override
    public Map<String, Value> constants() {
        Map<String, Value> constants = new LinkedHashMap<>();
        for (PaintError error : PaintError.values()) {
            if (error.own()) {
                constants.put(error.name(), new IntegerValue(error.code()));
            }
        }
        return constants;
    }

    /** The limits of canvases from the current settings. */
    public Limits limits() {
        PaintConfig settings = config.get();
        return new Limits(settings.get(PaintConfig.CANVAS_MIN), settings.get(PaintConfig.CANVAS_MAX));
    }

    /** The voxels a canvas operation processes per tick. */
    public int budget() {
        return config.get().get(PaintConfig.CANVAS_VOXELS_PER_TICK);
    }

    @Override
    public Map<String, NativeFunction> functions() {
        Map<String, NativeFunction> functions = new LinkedHashMap<>();
        functions.putAll(StyleFunctions.functions());
        functions.putAll(CanvasFunctions.functions(this::limits, world));
        functions.putAll(DrawFunctions.functions(this::limits, this::budget));
        functions.putAll(TransformFunctions.functions(this::limits, this::budget, world));
        functions.put(
                "INVENTORY_BLOCKS",
                Args.function(
                        "INVENTORY_BLOCKS",
                        java.util.List.of("result"),
                        call -> de.joernott.c0de.core.library.NativeResult.of(Args.blocksValue(world.inventoryBlocks(
                                call, (de.joernott.c0de.core.value.StructValue) call.argument("position")))),
                        de.joernott.c0de.core.library.NativeFunction.Parameter.required(
                                "position",
                                MinecraftLibraryDefinition.NAME + "/POSITION",
                                value -> value instanceof de.joernott.c0de.core.value.StructValue struct
                                        && struct.definition().equals(MinecraftLibraryDefinition.POSITION))));
        Args.add(
                functions,
                Args.function(
                        "RENDER_CANVAS",
                        java.util.List.of("missing"),
                        call -> Args.inParts(
                                call,
                                Integer.MAX_VALUE,
                                () -> world.render(
                                        call,
                                        Args.canvas(call, "canvas").copy(),
                                        (de.joernott.c0de.core.value.StructValue) call.argument("position"),
                                        config.get())),
                        Args.canvas("canvas"),
                        Args.position("position"),
                        Args.optionalPosition("input"),
                        Args.optionalPosition("tools"),
                        Args.optionalPosition("output"),
                        // What happens when blocks or the contents of inventories are missing (task 9.2)
                        Args.text("contents", "REQUIRED"),
                        Args.text("blocks", "REQUIRED")));
        Args.add(
                functions,
                Args.function(
                        "SAVE_CANVAS",
                        java.util.List.of(),
                        call -> {
                            String name = SchematicNames.canvas(Args.string(call, "file"));
                            Canvas canvas = Args.canvas(call, "canvas");
                            return SchematicsLibrary.writeFile(call, files, name, Args.flag(call, "overwrite"), () -> {
                                byte[] bytes = CanvasFile.write(canvas);
                                long max = config.get().get(PaintConfig.MAX_SCHEMATIC_SIZE);
                                if (bytes.length > max) {
                                    throw new PaintException(
                                            PaintError.SCHEMATIC_TOO_LARGE,
                                            name + " would have " + bytes.length + " bytes, more than " + max
                                                    + " (maxSchematicSize)");
                                }
                                return bytes;
                            });
                        },
                        Args.canvas("canvas"),
                        Args.text("file"),
                        Args.flag("overwrite", false)));
        Args.add(
                functions,
                Args.function(
                        "LOAD_CANVAS",
                        java.util.List.of("result"),
                        call -> {
                            String name = SchematicNames.canvas(Args.string(call, "file"));
                            long max = config.get().get(PaintConfig.MAX_SCHEMATIC_SIZE);
                            return files.read(
                                    call,
                                    name,
                                    max,
                                    bytes -> de.joernott.c0de.core.library.NativeResult.of(
                                            new CanvasValue(CanvasFile.read(name, bytes, limits()))));
                        },
                        Args.text("file")));
        Args.add(
                functions,
                Args.function(
                        "CANVAS_FROM_WORLD",
                        java.util.List.of("result"),
                        call -> de.joernott.c0de.core.library.NativeResult.of(new CanvasValue(world.fromWorld(
                                call,
                                (de.joernott.c0de.core.value.StructValue) call.argument("from"),
                                (de.joernott.c0de.core.value.StructValue) call.argument("to"),
                                ((de.joernott.c0de.core.value.BooleanValue) call.argument("air")).value(),
                                limits()))),
                        Args.position("from"),
                        Args.position("to"),
                        de.joernott.c0de.core.library.NativeFunction.Parameter.withDefault(
                                "air",
                                "BOOLEAN",
                                value -> value instanceof de.joernott.c0de.core.value.BooleanValue,
                                de.joernott.c0de.core.value.BooleanValue.FALSE)));
        return functions;
    }
}
