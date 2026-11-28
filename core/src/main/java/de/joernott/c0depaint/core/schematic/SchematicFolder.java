package de.joernott.c0depaint.core.schematic;

import de.joernott.c0depaint.core.PaintError;
import de.joernott.c0depaint.core.PaintException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * The folder {@code schematics} (tasks 9.5, 9.11 to 9.13): the files directly in it, by their plain names
 * ({@link SchematicNames}), and nothing else. Files that are links are neither read nor written nor listed, so no name
 * reaches a file outside of the folder. Used by the client, the runner and the stand-in of the GameTests; it doesn't
 * refer to client classes.
 */
public final class SchematicFolder {
    /** The most names a list returns. */
    private static final int MAX_NAMES = 10_000;

    private SchematicFolder() {}

    /** The bytes of a schematic or a canvas file. */
    public static byte[] read(Path root, String name, long maxBytes) {
        Path file = file(root, SchematicNames.any(name));
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new PaintException(PaintError.SCHEMATIC_NOT_FOUND, "There is no file " + name);
        }
        try {
            if (Files.size(file) > maxBytes) {
                throw new PaintException(
                        PaintError.SCHEMATIC_TOO_LARGE,
                        name + " has " + Files.size(file) + " bytes, more than the " + maxBytes + " the server reads");
            }
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new PaintException(PaintError.SCHEMATIC_NOT_FOUND, name + " can't be read: " + e.getMessage());
        }
    }

    /** The names of the schematics and canvas files in the folder, one per line; subfolders aren't visited. */
    public static byte[] list(Path root) {
        if (!Files.isDirectory(root)) {
            return new byte[0];
        }
        Path folder = real(root);
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(folder)) {
            files.filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    .map(file -> file.getFileName().toString())
                    .filter(SchematicNames::listed)
                    .limit(MAX_NAMES)
                    .forEach(name -> {
                        try {
                            names.add(SchematicNames.any(name));
                        } catch (IllegalArgumentException e) {
                            // A name that a program couldn't read anyway
                        }
                    });
        } catch (IOException e) {
            throw new PaintException(PaintError.SCHEMATIC_NOT_FOUND, "The folder can't be read: " + e.getMessage());
        }
        return String.join("\n", names).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Writes a schematic or a canvas file (tasks 9.11 and 9.12) directly into the folder, which is created if needed.
     * The file is written next to its place first and then moved there, so a reader never sees half a file.
     *
     * @param overwrite false to refuse a file that exists (SCHEMATIC_EXISTS)
     */
    public static void write(Path root, String name, byte[] bytes, boolean overwrite) {
        String checked = SchematicNames.any(name);
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new PaintException(
                    PaintError.SCHEMATIC_NOT_FOUND, "The folder schematics can't be created: " + e.getMessage());
        }
        Path file = file(root, checked);
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                throw new PaintException(PaintError.SCHEMATIC_EXISTS, name + " exists and is not a plain file");
            }
            if (!overwrite) {
                throw new PaintException(PaintError.SCHEMATIC_EXISTS, name + " exists already");
            }
        }
        try {
            Path temporary = Files.createTempFile(file.getParent(), ".c0de_paint-", ".tmp");
            try {
                Files.write(temporary, bytes);
                if (!overwrite) {
                    Files.move(temporary, file);
                } else {
                    try {
                        Files.move(
                                temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                    } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (java.nio.file.FileAlreadyExistsException e) {
            throw new PaintException(PaintError.SCHEMATIC_EXISTS, name + " exists already");
        } catch (IOException e) {
            throw new PaintException(PaintError.SCHEMATIC_NOT_FOUND, name + " can't be written: " + e.getMessage());
        }
    }

    /**
     * The path of a checked plain name: directly in the real folder. The check of the name already rules out every
     * other place; this makes sure of it.
     */
    private static Path file(Path root, String checked) {
        Path folder = real(root);
        Path file = folder.resolve(checked).normalize();
        if (!folder.equals(file.getParent())) {
            throw new IllegalArgumentException("The name " + checked + " leaves the folder schematics");
        }
        return file;
    }

    private static Path real(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            return path.toAbsolutePath().normalize();
        }
    }
}
