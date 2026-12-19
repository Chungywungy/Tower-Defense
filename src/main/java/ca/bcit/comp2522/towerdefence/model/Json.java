package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes the small subset of JSON the save files and wave file use.
 *
 * <p>JSON values are represented with plain Java objects: an object is a
 * {@code Map<String, Object>} that keeps its keys in order, an array is a
 * {@code List<Object>}, a whole number is a {@link Long}, and strings,
 * {@code true}/{@code false} and {@code null} are a {@link String}, a
 * {@link Boolean} and {@code null}. Numbers with a fraction or exponent are
 * rejected, since nothing in the files needs them.
 *
 * <p>The game has no JSON library, so this does the job with the course's
 * plain file IO: {@link SaveManager} and {@link WaveLoader} read a file into a
 * string and hand it here.
 *
 * @author Fawaz
 * @version 2026
 */
public final class Json {

    private static final String INDENT = "  ";

    private Json() {
    }


    /**
     * Parses a JSON document.
     *
     * @param text the document; must not be null
     * @return the value it holds: a map, list, number, string, boolean or null
     * @throws IllegalArgumentException if the text is empty or isn't valid JSON;
     *                                  the message says what was wrong and where
     */
    public static Object parse(final String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("it is empty");
        }
        return new Parser(text).document();
    }


    /**
     * Writes a value as an indented JSON document.
     *
     * <p>Objects and arrays of objects are spread over several lines; arrays
     * of plain values, such as a tile's {@code [x, y]}, stay on one line.
     *
     * @param value a map with string keys, a list, a number, a string, a
     *              boolean or null, nested as deeply as needed
     * @return the JSON text, ending with a newline
     * @throws IllegalArgumentException if the value holds anything else
     */
    public static String write(final Object value) {
        final StringBuilder out = new StringBuilder();
        writeValue(out, value, 0);
        return out.append(System.lineSeparator()).toString();
    }


    // ---- writing ----

    private static void writeValue(final StringBuilder out, final Object value, final int depth) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof String string) {
            writeString(out, string);
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else if (value instanceof Map<?, ?> map) {
            writeObject(out, map, depth);
        } else if (value instanceof List<?> list) {
            writeArray(out, list, depth);
        } else {
            throw new IllegalArgumentException("Can't write a " + value.getClass().getSimpleName() + " as JSON.");
        }
    }


    private static void writeObject(final StringBuilder out, final Map<?, ?> map, final int depth) {
        if (map.isEmpty()) {
            out.append("{}");
            return;
        }
        out.append('{').append(System.lineSeparator());
        int index = 0;
        for (final Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("JSON object keys must be strings.");
            }
            out.append(INDENT.repeat(depth + 1));
            writeString(out, key);
            out.append(": ");
            writeValue(out, entry.getValue(), depth + 1);
            index++;
            if (index < map.size()) {
                out.append(',');
            }
            out.append(System.lineSeparator());
        }
        out.append(INDENT.repeat(depth)).append('}');
    }


    private static void writeArray(final StringBuilder out, final List<?> list, final int depth) {
        final boolean flat = list.stream().noneMatch(item -> item instanceof Map || item instanceof List);
        if (flat) {
            out.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    out.append(", ");
                }
                writeValue(out, list.get(i), depth);
            }
            out.append(']');
            return;
        }
        out.append('[').append(System.lineSeparator());
        for (int i = 0; i < list.size(); i++) {
            out.append(INDENT.repeat(depth + 1));
            writeValue(out, list.get(i), depth + 1);
            if (i < list.size() - 1) {
                out.append(',');
            }
            out.append(System.lineSeparator());
        }
        out.append(INDENT.repeat(depth)).append(']');
    }


    private static void writeString(final StringBuilder out, final String string) {
        out.append('"');
        for (final char c : string.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < ' ') {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }


    // ---- reading ----

    /**
     * A recursive-descent parser over one document.
     */
    private static final class Parser {

        private static final int HEX_DIGITS = 4;
        private static final int HEX_RADIX = 16;

        private final String text;
        private int position;

        Parser(final String text) {
            this.text = text;
            this.position = 0;
        }


        Object document() {
            skipWhitespace();
            final Object value = value();
            skipWhitespace();
            if (position < text.length()) {
                throw error("unexpected text after the end");
            }
            return value;
        }


        private Object value() {
            if (position >= text.length()) {
                throw error("it ends too early");
            }
            final char c = text.charAt(position);
            return switch (c) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> string();
                case 't' -> literal("true", Boolean.TRUE);
                case 'f' -> literal("false", Boolean.FALSE);
                case 'n' -> literal("null", null);
                default -> {
                    if (c == '-' || Character.isDigit(c)) {
                        yield number();
                    }
                    throw error("unexpected '" + c + "'");
                }
            };
        }


        private Map<String, Object> object() {
            final Map<String, Object> map = new LinkedHashMap<>();
            expect('{');
            skipWhitespace();
            if (peek() == '}') {
                position++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (peek() != '"') {
                    throw error("expected a key in quotes");
                }
                final String key = string();
                if (map.containsKey(key)) {
                    throw error("the key \"" + key + "\" appears twice");
                }
                skipWhitespace();
                expect(':');
                skipWhitespace();
                map.put(key, value());
                skipWhitespace();
                if (peek() == ',') {
                    position++;
                } else {
                    expect('}');
                    return map;
                }
            }
        }


        private List<Object> array() {
            final List<Object> list = new ArrayList<>();
            expect('[');
            skipWhitespace();
            if (peek() == ']') {
                position++;
                return list;
            }
            while (true) {
                skipWhitespace();
                list.add(value());
                skipWhitespace();
                if (peek() == ',') {
                    position++;
                } else {
                    expect(']');
                    return list;
                }
            }
        }


        private String string() {
            expect('"');
            final StringBuilder out = new StringBuilder();
            while (true) {
                if (position >= text.length()) {
                    throw error("a string is never closed");
                }
                final char c = text.charAt(position++);
                if (c == '"') {
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (position >= text.length()) {
                    throw error("a string is never closed");
                }
                final char escaped = text.charAt(position++);
                switch (escaped) {
                    case '"', '\\', '/' -> out.append(escaped);
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> out.append(unicode());
                    default -> throw error("unknown escape \\" + escaped);
                }
            }
        }


        private char unicode() {
            if (position + HEX_DIGITS > text.length()) {
                throw error("a \\u escape is cut short");
            }
            try {
                final int code = Integer.parseInt(text.substring(position, position + HEX_DIGITS), HEX_RADIX);
                position += HEX_DIGITS;
                return (char) code;
            } catch (final NumberFormatException e) {
                throw error("a \\u escape isn't hexadecimal");
            }
        }


        private Long number() {
            final int start = position;
            if (peek() == '-') {
                position++;
            }
            while (position < text.length() && Character.isDigit(text.charAt(position))) {
                position++;
            }
            if (position < text.length() && ".eE".indexOf(text.charAt(position)) >= 0) {
                throw error("only whole numbers are allowed");
            }
            try {
                return Long.parseLong(text.substring(start, position));
            } catch (final NumberFormatException e) {
                position = start;
                throw error("a number is not valid");
            }
        }


        private Object literal(final String word, final Object result) {
            if (!text.startsWith(word, position)) {
                throw error("unexpected text");
            }
            position += word.length();
            return result;
        }


        private void expect(final char c) {
            if (peek() != c) {
                throw error("expected '" + c + "'");
            }
            position++;
        }


        private char peek() {
            if (position >= text.length()) {
                throw error("it ends too early");
            }
            return text.charAt(position);
        }


        private void skipWhitespace() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
        }


        private IllegalArgumentException error(final String problem) {
            final int line = 1 + (int) text.substring(0, Math.min(position, text.length())).chars()
                    .filter(c -> c == '\n').count();
            return new IllegalArgumentException(problem + " (line " + line + ")");
        }
    }
}