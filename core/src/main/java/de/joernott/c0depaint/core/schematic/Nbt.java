package de.joernott.c0depaint.core.schematic;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Named Binary Tag, the format of the files of Minecraft, without Minecraft (task 9.4). Tags are plain Java values:
 * {@link Byte}, {@link Short}, {@link Integer}, {@link Long}, {@link Float}, {@link Double}, {@code byte[]},
 * {@link String}, {@link List} (a list tag), {@link Map} with insertion order (a compound), {@code int[]} and
 * {@code long[]}.
 *
 * <p>Reading is limited, so that a hostile file can't exhaust the server: the depth of nesting, the number of
 * elements of lists and arrays and the size of the uncompressed data.
 */
public final class Nbt {
    private static final int END = 0;
    private static final int BYTE = 1;
    private static final int SHORT = 2;
    private static final int INT = 3;
    private static final int LONG = 4;
    private static final int FLOAT = 5;
    private static final int DOUBLE = 6;
    private static final int BYTE_ARRAY = 7;
    private static final int STRING = 8;
    private static final int LIST = 9;
    private static final int COMPOUND = 10;
    private static final int INT_ARRAY = 11;
    private static final int LONG_ARRAY = 12;

    /** The deepest nesting that Minecraft accepts too. */
    private static final int MAX_DEPTH = 512;

    private static final Pattern PLAIN_KEY = Pattern.compile("[A-Za-z0-9._+-]+");

    private Nbt() {}

    /** The problem of a file that isn't valid NBT, or is too large. */
    public static final class NbtException extends RuntimeException {
        public NbtException(String message) {
            super(message);
        }
    }

    /**
     * Reads the root compound of gzipped (or uncompressed) NBT.
     *
     * @param data the bytes of the file
     * @param maxBytes the most bytes the uncompressed data may have
     * @throws NbtException if the data isn't NBT with a compound as root or is larger than allowed
     */
    public static Map<String, Object> read(byte[] data, long maxBytes) {
        try (InputStream raw = open(data);
                DataInputStream in = new DataInputStream(new Limited(raw, maxBytes))) {
            int type = in.readUnsignedByte();
            if (type != COMPOUND) {
                throw new NbtException("The root of the file is not a compound");
            }
            in.readUTF();
            return compound(in, 0, maxBytes);
        } catch (EOFException e) {
            throw new NbtException("The file ends too early");
        } catch (IOException e) {
            throw new NbtException(e.getMessage() == null ? "The file can't be read" : e.getMessage());
        }
    }

    private static InputStream open(byte[] data) throws IOException {
        boolean gzip = data.length >= 2 && (data[0] & 0xFF) == 0x1F && (data[1] & 0xFF) == 0x8B;
        InputStream in = new ByteArrayInputStream(data);
        return new BufferedInputStream(gzip ? new GZIPInputStream(in) : in);
    }

    private static Map<String, Object> compound(DataInputStream in, int depth, long maxBytes) throws IOException {
        if (depth > MAX_DEPTH) {
            throw new NbtException("The data is nested deeper than " + MAX_DEPTH);
        }
        Map<String, Object> compound = new LinkedHashMap<>();
        while (true) {
            int type = in.readUnsignedByte();
            if (type == END) {
                return compound;
            }
            String name = in.readUTF();
            compound.put(name, payload(in, type, depth + 1, maxBytes));
        }
    }

    private static Object payload(DataInputStream in, int type, int depth, long maxBytes) throws IOException {
        return switch (type) {
            case BYTE -> in.readByte();
            case SHORT -> in.readShort();
            case INT -> in.readInt();
            case LONG -> in.readLong();
            case FLOAT -> in.readFloat();
            case DOUBLE -> in.readDouble();
            case BYTE_ARRAY -> {
                byte[] array = new byte[length(in, 1, maxBytes)];
                in.readFully(array);
                yield array;
            }
            case STRING -> in.readUTF();
            case LIST -> {
                int elementType = in.readUnsignedByte();
                int length = length(in, 1, maxBytes);
                if (depth > MAX_DEPTH) {
                    throw new NbtException("The data is nested deeper than " + MAX_DEPTH);
                }
                List<Object> list = new ArrayList<>(Math.min(length, 1024));
                for (int i = 0; i < length; i++) {
                    if (elementType == END) {
                        throw new NbtException("A list of END tags has elements");
                    }
                    list.add(payload(in, elementType, depth + 1, maxBytes));
                }
                yield list;
            }
            case COMPOUND -> compound(in, depth, maxBytes);
            case INT_ARRAY -> {
                int[] array = new int[length(in, 4, maxBytes)];
                for (int i = 0; i < array.length; i++) {
                    array[i] = in.readInt();
                }
                yield array;
            }
            case LONG_ARRAY -> {
                long[] array = new long[length(in, 8, maxBytes)];
                for (int i = 0; i < array.length; i++) {
                    array[i] = in.readLong();
                }
                yield array;
            }
            default -> throw new NbtException("Unknown tag type " + type);
        };
    }

    /** The length of a list or array, which can't be larger than the data allows. */
    private static int length(DataInputStream in, int bytesPerElement, long maxBytes) throws IOException {
        int length = in.readInt();
        if (length < 0 || (long) length * bytesPerElement > maxBytes) {
            throw new NbtException("A list or array has " + length + " elements, more than the file may have");
        }
        return length;
    }

    /** Writes a root compound as gzipped NBT, the form of schematic files. */
    public static byte[] write(Map<String, Object> root) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeByte(COMPOUND);
            out.writeUTF("");
            writeCompound(out, root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** Writes a root compound as uncompressed NBT, e.g. the header of an Axiom blueprint. */
    public static byte[] writeUncompressed(Map<String, Object> root) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(COMPOUND);
            out.writeUTF("");
            writeCompound(out, root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    private static void writeCompound(DataOutputStream out, Map<?, ?> compound) throws IOException {
        for (Map.Entry<?, ?> entry : compound.entrySet()) {
            out.writeByte(type(entry.getValue()));
            out.writeUTF((String) entry.getKey());
            writePayload(out, entry.getValue());
        }
        out.writeByte(END);
    }

    private static void writePayload(DataOutputStream out, Object value) throws IOException {
        switch (value) {
            case Byte b -> out.writeByte(b);
            case Short s -> out.writeShort(s);
            case Integer i -> out.writeInt(i);
            case Long l -> out.writeLong(l);
            case Float f -> out.writeFloat(f);
            case Double d -> out.writeDouble(d);
            case byte[] array -> {
                out.writeInt(array.length);
                out.write(array);
            }
            case String s -> out.writeUTF(s);
            case List<?> list -> {
                List<?> elements = homogeneous(list);
                out.writeByte(elements.isEmpty() ? END : type(elements.getFirst()));
                out.writeInt(elements.size());
                for (Object element : elements) {
                    writePayload(out, element);
                }
            }
            case Map<?, ?> map -> writeCompound(out, map);
            case int[] array -> {
                out.writeInt(array.length);
                for (int i : array) {
                    out.writeInt(i);
                }
            }
            case long[] array -> {
                out.writeInt(array.length);
                for (long l : array) {
                    out.writeLong(l);
                }
            }
            default ->
                throw new IllegalArgumentException(
                        "Not a tag: " + value.getClass().getSimpleName());
        }
    }

    /**
     * The elements of a list tag, which all have one type: a list with several types (allowed in SNBT since Minecraft
     * 1.21.5) is written as Minecraft writes it, every element that isn't a compound wrapped in a compound with the
     * key "".
     */
    private static List<?> homogeneous(List<?> list) {
        if (list.stream().map(Nbt::type).distinct().count() <= 1) {
            return list;
        }
        List<Object> wrapped = new ArrayList<>();
        for (Object element : list) {
            wrapped.add(element instanceof Map<?, ?> ? element : Map.of("", element));
        }
        return wrapped;
    }

    private static int type(Object value) {
        return switch (value) {
            case Byte b -> BYTE;
            case Short s -> SHORT;
            case Integer i -> INT;
            case Long l -> LONG;
            case Float f -> FLOAT;
            case Double d -> DOUBLE;
            case byte[] array -> BYTE_ARRAY;
            case String s -> STRING;
            case List<?> list -> LIST;
            case Map<?, ?> map -> COMPOUND;
            case int[] array -> INT_ARRAY;
            case long[] array -> LONG_ARRAY;
            default ->
                throw new IllegalArgumentException(
                        "Not a tag: " + value.getClass().getSimpleName());
        };
    }

    /** The SNBT text of a tag, as {@code /data get} shows it and Minecraft's TagParser reads it. */
    public static String snbt(Object value) {
        StringBuilder text = new StringBuilder();
        snbt(text, value);
        return text.toString();
    }

    private static void snbt(StringBuilder text, Object value) {
        switch (value) {
            case Byte b -> text.append(b).append('b');
            case Short s -> text.append(s).append('s');
            case Integer i -> text.append(i);
            case Long l -> text.append(l).append('L');
            case Float f -> text.append(f).append('f');
            case Double d -> text.append(d).append('d');
            case String s -> quote(text, s);
            case byte[] array -> {
                text.append("[B;");
                for (int i = 0; i < array.length; i++) {
                    text.append(i == 0 ? "" : ",").append(array[i]).append('B');
                }
                text.append(']');
            }
            case int[] array -> {
                text.append("[I;");
                for (int i = 0; i < array.length; i++) {
                    text.append(i == 0 ? "" : ",").append(array[i]);
                }
                text.append(']');
            }
            case long[] array -> {
                text.append("[L;");
                for (int i = 0; i < array.length; i++) {
                    text.append(i == 0 ? "" : ",").append(array[i]).append('L');
                }
                text.append(']');
            }
            case List<?> list -> {
                text.append('[');
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) {
                        text.append(',');
                    }
                    snbt(text, list.get(i));
                }
                text.append(']');
            }
            case Map<?, ?> map -> {
                text.append('{');
                boolean first = true;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (!first) {
                        text.append(',');
                    }
                    first = false;
                    String key = (String) entry.getKey();
                    if (PLAIN_KEY.matcher(key).matches()) {
                        text.append(key);
                    } else {
                        quote(text, key);
                    }
                    text.append(':');
                    snbt(text, entry.getValue());
                }
                text.append('}');
            }
            default ->
                throw new IllegalArgumentException(
                        "Not a tag: " + value.getClass().getSimpleName());
        }
    }

    /** A string in double quotes with the escapes of SNBT; line breaks become \n, so the text stays on one line. */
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
                default -> text.append(c);
            }
        }
        text.append('"');
    }

    /**
     * The compound of an SNBT text, as {@link #snbt} and Minecraft write it (task 9.11): the data of blocks, which a
     * canvas keeps as text, for the files of EXPORT_SCHEMATIC.
     *
     * @throws NbtException if the text isn't a compound in SNBT
     */
    public static Map<String, Object> parse(String text) {
        SnbtParser parser = new SnbtParser(text);
        Object value = parser.value(0);
        parser.skipSpaces();
        if (parser.pos != text.length()) {
            throw parser.error("text after the end");
        }
        if (!(value instanceof Map<?, ?> map)) {
            throw new NbtException("The data is not a compound: " + text);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> compound = (Map<String, Object>) map;
        return compound;
    }

    /** Reads SNBT: compounds, lists, arrays, numbers with their suffixes, quoted and plain strings. */
    private static final class SnbtParser {
        private static final Pattern DOUBLE =
                Pattern.compile("[-+]?(?:[0-9]+[.]?|[0-9]*[.][0-9]+)(?:e[-+]?[0-9]+)?d?", Pattern.CASE_INSENSITIVE);
        private static final Pattern FLOAT =
                Pattern.compile("[-+]?(?:[0-9]+[.]?|[0-9]*[.][0-9]+)(?:e[-+]?[0-9]+)?f", Pattern.CASE_INSENSITIVE);
        private static final Pattern INTEGER = Pattern.compile("[-+]?(?:0|[1-9][0-9]*)([bslBSL]?)");

        private final String text;
        private int pos;

        SnbtParser(String text) {
            this.text = text;
        }

        NbtException error(String problem) {
            return new NbtException("Not valid SNBT at character " + pos + ": " + problem);
        }

        void skipSpaces() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        boolean consume(char c) {
            skipSpaces();
            if (pos < text.length() && text.charAt(pos) == c) {
                pos++;
                return true;
            }
            return false;
        }

        void expect(char c) {
            if (!consume(c)) {
                throw error("expected " + c);
            }
        }

        Object value(int depth) {
            if (depth > MAX_DEPTH) {
                throw error("nested deeper than " + MAX_DEPTH);
            }
            skipSpaces();
            if (pos >= text.length()) {
                throw error("the text ends too early");
            }
            char c = text.charAt(pos);
            if (c == '{') {
                return compound(depth);
            }
            if (c == '[') {
                return list(depth);
            }
            if (c == '"' || c == '\'') {
                return quoted();
            }
            return plain(word());
        }

        Map<String, Object> compound(int depth) {
            expect('{');
            Map<String, Object> compound = new LinkedHashMap<>();
            if (consume('}')) {
                return compound;
            }
            do {
                skipSpaces();
                if (pos >= text.length()) {
                    throw error("the compound has no }");
                }
                char c = text.charAt(pos);
                String key = c == '"' || c == '\'' ? quoted() : word();
                if (key.isEmpty() && c != '"' && c != '\'') {
                    throw error("a key is missing");
                }
                expect(':');
                compound.put(key, value(depth + 1));
            } while (consume(','));
            expect('}');
            return compound;
        }

        Object list(int depth) {
            expect('[');
            skipSpaces();
            // Arrays: [B; ...], [I; ...], [L; ...]
            if (pos + 1 < text.length() && text.charAt(pos + 1) == ';' && "BIL".indexOf(text.charAt(pos)) >= 0) {
                char kind = text.charAt(pos);
                pos += 2;
                List<Long> numbers = new ArrayList<>();
                if (!consume(']')) {
                    do {
                        Object number = plain(word());
                        if (!(number instanceof Number n) || number instanceof Float || number instanceof Double) {
                            throw error("an array has an element that isn't a whole number");
                        }
                        numbers.add(n.longValue());
                    } while (consume(','));
                    expect(']');
                }
                return switch (kind) {
                    case 'B' -> {
                        byte[] array = new byte[numbers.size()];
                        for (int i = 0; i < array.length; i++) {
                            array[i] = numbers.get(i).byteValue();
                        }
                        yield array;
                    }
                    case 'I' -> numbers.stream().mapToInt(Long::intValue).toArray();
                    default -> numbers.stream().mapToLong(Long::longValue).toArray();
                };
            }
            List<Object> list = new ArrayList<>();
            if (consume(']')) {
                return list;
            }
            do {
                list.add(value(depth + 1));
            } while (consume(','));
            expect(']');
            return list;
        }

        String quoted() {
            char quote = text.charAt(pos++);
            StringBuilder s = new StringBuilder();
            while (pos < text.length()) {
                char c = text.charAt(pos++);
                if (c == quote) {
                    return s.toString();
                }
                if (c != '\\') {
                    s.append(c);
                    continue;
                }
                if (pos >= text.length()) {
                    break;
                }
                char escaped = text.charAt(pos++);
                switch (escaped) {
                    case 'n' -> s.append('\n');
                    case 'r' -> s.append('\r');
                    case 't' -> s.append('\t');
                    case 'b' -> s.append('\b');
                    case 'f' -> s.append('\f');
                    case 's' -> s.append(' ');
                    case 'u' -> {
                        if (pos + 4 > text.length()) {
                            throw error("an escape \\u has less than four digits");
                        }
                        try {
                            s.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException e) {
                            throw error("an escape \\u has a character that isn't hexadecimal");
                        }
                        pos += 4;
                    }
                    default -> s.append(escaped);
                }
            }
            throw error("a string has no closing quote");
        }

        /** An unquoted word: letters, digits and _-.+ */
        String word() {
            skipSpaces();
            int start = pos;
            while (pos < text.length()) {
                char c = text.charAt(pos);
                if (Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '.' || c == '+') {
                    pos++;
                } else {
                    break;
                }
            }
            return text.substring(start, pos);
        }

        /** A number with its type, true and false as bytes, other words as strings. */
        Object plain(String word) {
            if (word.isEmpty()) {
                throw error("a value is missing");
            }
            try {
                java.util.regex.Matcher integer = INTEGER.matcher(word);
                if (integer.matches()) {
                    String digits = integer.group(1).isEmpty() ? word : word.substring(0, word.length() - 1);
                    return switch (integer.group(1)) {
                        case "b", "B" -> Byte.parseByte(digits);
                        case "s", "S" -> Short.parseShort(digits);
                        case "l", "L" -> Long.parseLong(digits);
                        default -> Integer.parseInt(digits);
                    };
                }
                if (FLOAT.matcher(word).matches()) {
                    return Float.parseFloat(word.substring(0, word.length() - 1));
                }
                if (DOUBLE.matcher(word).matches() && (word.contains(".") || word.matches("(?i).*[ed].*"))) {
                    String number = word.toLowerCase(java.util.Locale.ROOT).endsWith("d")
                            ? word.substring(0, word.length() - 1)
                            : word;
                    return Double.parseDouble(number);
                }
            } catch (NumberFormatException e) {
                // Too large for its type: Minecraft keeps such a word as a string
            }
            if (word.equalsIgnoreCase("true")) {
                return (byte) 1;
            }
            if (word.equalsIgnoreCase("false")) {
                return (byte) 0;
            }
            return word;
        }
    }

    /** A stream that fails when more than a number of bytes are read from it. */
    private static final class Limited extends java.io.FilterInputStream {
        private final long max;
        private long read;

        Limited(InputStream in, long max) {
            super(in);
            this.max = max;
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0) {
                count(1);
            }
            return b;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            int n = super.read(buffer, offset, length);
            if (n > 0) {
                count(n);
            }
            return n;
        }

        private void count(long n) {
            read += n;
            if (read > max) {
                throw new NbtException("The data is larger than " + max + " bytes");
            }
        }
    }
}
