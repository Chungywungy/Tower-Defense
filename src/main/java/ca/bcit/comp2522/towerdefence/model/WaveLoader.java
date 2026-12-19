package ca.bcit.comp2522.towerdefence.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads the waves the game plays from the wave file.
 *
 * <p>The wave file ships with the game, inside its resources, and the game
 * only ever reads it. Each wave is a list of people to spawn, and each entry
 * gives the person's type, speed, hit points, and the delay in milliseconds
 * from the start of the wave until it spawns:
 * <pre>
 * {
 *   "waves": [
 *     [
 *       { "type": "ALLY", "speed": "NORMAL", "hp": 10, "delayMs": 0 },
 *       { "type": "INTRUDER", "speed": "FAST", "hp": 6, "delayMs": 1500 }
 *     ]
 *   ]
 * }
 * </pre>
 *
 * <p>Unlike the save files there is no sensible default to fall back on, so
 * a missing or damaged wave file is reported with a {@link SaveLoadException}
 * and the game can't start a run.
 *
 * @author Fawaz
 * @version 2026
 */
public final class WaveLoader {

    /** Where the wave file is, inside the game's resources. */
    public static final String DEFAULT_RESOURCE = "/waves/waves.json";

    private static final String NAME = "The wave file";

    private WaveLoader() {
    }


    /**
     * Loads the waves from a file in the game's resources.
     *
     * @param resource the file's path inside the resources, such as {@value #DEFAULT_RESOURCE}
     * @return the waves, in order; never null or empty
     * @throws SaveLoadException if the file is missing, unreadable or damaged
     */
    public static List<Wave> loadResource(final String resource) throws SaveLoadException {
        try (InputStream stream = WaveLoader.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new SaveLoadException(NAME + " " + resource + " is missing.");
            }
            return parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (final IOException e) {
            throw new SaveLoadException(NAME + " " + resource + " couldn't be read.", e);
        }
    }


    /**
     * Reads waves from the text of a wave file.
     *
     * @param text the file's contents; must not be null
     * @return the waves, in order; never null or empty
     * @throws SaveLoadException if the text is empty, isn't valid JSON, or describes invalid waves
     */
    public static List<Wave> parse(final String text) throws SaveLoadException {
        try {
            final Map<String, Object> file = JsonFields.object(Json.parse(text), "the file");
            final List<Object> waveList = JsonFields.array(file, "waves");
            if (waveList.isEmpty()) {
                throw new IllegalArgumentException("there must be at least one wave");
            }
            final List<Wave> waves = new ArrayList<>();
            for (int w = 0; w < waveList.size(); w++) {
                waves.add(readWave(waveList.get(w), w + 1));
            }
            return List.copyOf(waves);
        } catch (final IllegalArgumentException e) {
            throw new SaveLoadException(NAME + " is damaged: " + e.getMessage() + ".", e);
        }
    }


    private static Wave readWave(final Object value, final int number) {
        if (!(value instanceof List<?> entryList) || entryList.isEmpty()) {
            throw new IllegalArgumentException("wave " + number + " must be a list of at least one person");
        }
        final List<SpawnEntry> entries = new ArrayList<>();
        for (int e = 0; e < entryList.size(); e++) {
            final String where = "wave " + number + ", person " + (e + 1);
            try {
                final Map<String, Object> entry = JsonFields.object(entryList.get(e), where);
                entries.add(new SpawnEntry(
                        JsonFields.constant(entry, "type", PersonType.class),
                        JsonFields.constant(entry, "speed", Speed.class),
                        JsonFields.integer(entry, "hp", 1, Integer.MAX_VALUE),
                        JsonFields.integer(entry, "delayMs", 0, Integer.MAX_VALUE)));
            } catch (final IllegalArgumentException ex) {
                throw new IllegalArgumentException(where + ": " + ex.getMessage(), ex);
            }
        }
        return new Wave(entries);
    }
}