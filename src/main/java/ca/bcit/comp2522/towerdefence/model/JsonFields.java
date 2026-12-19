package ca.bcit.comp2522.towerdefence.model;

import java.util.List;
import java.util.Map;

/**
 * Reads typed, checked fields out of parsed JSON, for {@link SaveManager} and
 * {@link WaveLoader}.
 *
 * <p>A file can be valid JSON and still be wrong: a key missing, a string
 * where a number belongs, a number out of range. Each method here checks one
 * field and throws {@link IllegalArgumentException} with a message naming
 * the field and what was wrong with it, which the callers turn into a
 * {@link SaveLoadException} for the player.
 *
 * @author Fawaz
 * @version 2026
 */
final class JsonFields {

    private JsonFields() {
    }


    /**
     * Returns a value as a JSON object.
     *
     * @param value the parsed value
     * @param what  a description of the value for error messages, such as "the file" or "tower 2"
     * @return the object
     * @throws IllegalArgumentException if the value isn't an object
     */
    @SuppressWarnings("unchecked")
    static Map<String, Object> object(final Object value, final String what) {
        if (!(value instanceof Map<?, ?>)) {
            throw new IllegalArgumentException(what + " must be a JSON object");
        }
        return (Map<String, Object>) value;
    }


    /**
     * Returns a field that must be a whole number in a range.
     *
     * @param object the object holding the field
     * @param key    the field's name
     * @param min    the smallest value allowed
     * @param max    the largest value allowed
     * @return the value
     * @throws IllegalArgumentException if the field is missing, not a whole number, or out of range
     */
    static int integer(final Map<String, Object> object, final String key, final int min, final int max) {
        final Object value = require(object, key);
        if (!(value instanceof Long number)) {
            throw new IllegalArgumentException("\"" + key + "\" must be a whole number");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException("\"" + key + "\" must be from " + min + " to " + max
                    + ", got " + number);
        }
        return number.intValue();
    }


    /**
     * Returns a field that must be true or false.
     *
     * @param object the object holding the field
     * @param key    the field's name
     * @return the value
     * @throws IllegalArgumentException if the field is missing or not a boolean
     */
    static boolean bool(final Map<String, Object> object, final String key) {
        final Object value = require(object, key);
        if (!(value instanceof Boolean flag)) {
            throw new IllegalArgumentException("\"" + key + "\" must be true or false");
        }
        return flag;
    }


    /**
     * Returns a field that must be the name of one of an enum's constants.
     *
     * @param object the object holding the field
     * @param key    the field's name
     * @param type   the enum
     * @param <E>    the enum's type
     * @return the constant
     * @throws IllegalArgumentException if the field is missing, not a string, or not a constant's name
     */
    static <E extends Enum<E>> E constant(final Map<String, Object> object, final String key,
                                          final Class<E> type) {
        final Object value = require(object, key);
        if (!(value instanceof String name)) {
            throw new IllegalArgumentException("\"" + key + "\" must be text");
        }
        try {
            return Enum.valueOf(type, name);
        } catch (final IllegalArgumentException e) {
            throw new IllegalArgumentException("\"" + key + "\" can't be \"" + name + "\"");
        }
    }


    /**
     * Returns a field that must be an array.
     *
     * @param object the object holding the field
     * @param key    the field's name
     * @return the array's items
     * @throws IllegalArgumentException if the field is missing or not an array
     */
    static List<Object> array(final Map<String, Object> object, final String key) {
        final Object value = require(object, key);
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException("\"" + key + "\" must be a list");
        }
        return List.copyOf(list);
    }


    /**
     * Returns an item that must be an array of exactly two whole numbers, such as a tile's {@code [x, y]}.
     *
     * @param object the object holding the field
     * @param key    the field's name
     * @return the two numbers
     * @throws IllegalArgumentException if the field is missing, not a pair, or not whole numbers in int range
     */
    static int[] pair(final Map<String, Object> object, final String key) {
        final List<Object> items = array(object, key);
        if (items.size() != 2 || !(items.get(0) instanceof Long first) || !(items.get(1) instanceof Long second)) {
            throw new IllegalArgumentException("\"" + key + "\" must be two whole numbers, like [3, 5]");
        }
        if (first < 0 || second < 0 || first > Integer.MAX_VALUE || second > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("\"" + key + "\" must not be negative");
        }
        return new int[]{first.intValue(), second.intValue()};
    }


    private static Object require(final Map<String, Object> object, final String key) {
        if (!object.containsKey(key)) {
            throw new IllegalArgumentException("\"" + key + "\" is missing");
        }
        return object.get(key);
    }
}