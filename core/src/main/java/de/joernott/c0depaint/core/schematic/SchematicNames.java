package de.joernott.c0depaint.core.schematic;

import java.util.Locale;
import java.util.Set;

/**
 * The names of the files in the folder {@code schematics} (docs/concept.md#files): plain file names in the folder
 * itself, without folders. A name has no character that separates folders or drives on any system ({@code / \ :}), no
 * other character that file systems refuse, no hidden characters and isn't a name that Windows reserves for devices,
 * so it can only ever name a file directly in the folder. Checked on the server before a request is sent and again
 * on the client before it reads or writes anything (tasks 9.5 and 9.13).
 */
public final class SchematicNames {
    /** The longest name. */
    public static final int MAX_LENGTH = 255;

    /** The extension of the files of canvases. */
    public static final String CANVAS = ".canvas";

    /** Characters that separate folders or drives ({@code / \ :}) or that file systems don't allow. */
    private static final String FORBIDDEN = "/\\:*?\"<>|";

    /** The names of devices on Windows, which are refused with any extension. */
    private static final Set<String> DEVICES = Set.of(
            "con", "prn", "aux", "nul", "conin$", "conout$", "com0", "com1", "com2", "com3", "com4", "com5", "com6",
            "com7", "com8", "com9", "lpt0", "lpt1", "lpt2", "lpt3", "lpt4", "lpt5", "lpt6", "lpt7", "lpt8", "lpt9");

    private SchematicNames() {}

    /**
     * Checks the name of a schematic file.
     *
     * @throws IllegalArgumentException with the reason if the name isn't allowed
     */
    public static String file(String name) {
        String checked = plain(name);
        if (!schematic(checked)) {
            throw new IllegalArgumentException("The schematic " + checked + " is not a .litematic, .nbt or .bp file");
        }
        return checked;
    }

    /**
     * Checks the name of a canvas file of LOAD_CANVAS and SAVE_CANVAS (task 9.12); a name without the extension
     * {@code .canvas} gets it.
     *
     * @throws IllegalArgumentException with the reason if the name isn't allowed
     */
    public static String canvas(String name) {
        String full = name != null
                        && !name.isEmpty()
                        && !name.toLowerCase(Locale.ROOT).endsWith(CANVAS)
                ? name + CANVAS
                : name;
        return plain(full);
    }

    /**
     * Checks a name that the client reads or writes for the server: a schematic or a canvas file. Nothing else can be
     * read or written.
     *
     * @throws IllegalArgumentException with the reason if the name isn't allowed
     */
    public static String any(String name) {
        String checked = plain(name);
        if (!listed(checked)) {
            throw new IllegalArgumentException(
                    checked + " is not a .litematic, .nbt, .bp or .canvas file; only these are read and written");
        }
        return checked;
    }

    /** True for the names of the files that c0de_paint/schematics lists. */
    public static boolean listed(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return schematic(lower) || lower.endsWith(CANVAS);
    }

    private static boolean schematic(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".litematic") || lower.endsWith(".nbt") || lower.endsWith(".bp");
    }

    /** A plain file name, or the reason why it isn't one. */
    private static String plain(String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("The name of the file is empty");
        }
        if (name.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("The name is longer than " + MAX_LENGTH + " characters");
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isISOControl(c) || hidden(c)) {
                throw new IllegalArgumentException(
                        "The name has the hidden character \\u" + String.format("%04X", (int) c));
            }
            if (FORBIDDEN.indexOf(c) >= 0) {
                throw new IllegalArgumentException("The name " + name + " has the character " + c
                        + ", which isn't allowed; files are names in the folder schematics, without folders");
            }
        }
        if (name.equals(".")
                || name.equals("..")
                || !name.strip().equals(name)
                || name.endsWith(".")
                || name.startsWith(".")) {
            throw new IllegalArgumentException("The name '" + name + "' isn't allowed");
        }
        String base = name.toLowerCase(Locale.ROOT);
        int dot = base.indexOf('.');
        if (DEVICES.contains((dot < 0 ? base : base.substring(0, dot)).strip())) {
            throw new IllegalArgumentException("The name " + name + " is reserved for a device on Windows");
        }
        return name;
    }

    /** Invisible characters and those that change the direction of text, which can hide a name. */
    private static boolean hidden(char c) {
        return (c >= '​' && c <= '‏')
                || (c >= '‪' && c <= '‮')
                || (c >= '⁠' && c <= '⁩')
                || c == '﻿'
                || c == '­'
                || Character.getType(c) == Character.FORMAT;
    }
}
