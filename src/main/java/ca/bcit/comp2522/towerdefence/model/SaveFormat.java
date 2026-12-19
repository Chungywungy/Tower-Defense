package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Writes {@link SaveData} as text and reads it back.
 *
 * <p>The format is plain text, one item per line, so a save can be read and
 * fixed by hand. The first line names the format and its version; a reader
 * refuses a newer version instead of guessing. Then come the game's numbers,
 * one {@code name value} pair per line, in any order, and one line per
 * tower. For example:
 *
 * <pre>
 * tower-defence-save 1
 * waveSet default-v1
 * wavesCleared 2
 * cash 140
 * health 85
 * enemiesKilled 9
 * alliesSaved 12
 * moneyEarned 240
 * tower ATTACKER 3 4 2 active AUTO_INTRUDERS
 * tower SCANNER 5 1 1 held MANUAL
 * </pre>
 *
 * <p>Blank lines and lines starting with {@code #} are ignored.
 *
 * @author Jake
 * @version 2026
 */
public final class SaveFormat {

    /** The word the first line starts with. */
    public static final String MAGIC = "tower-defence-save";

    /** The version this class writes, and the newest it can read. */
    public static final int VERSION = 1;

    private static final String WAVE_SET = "waveSet";
    private static final String WAVES_CLEARED = "wavesCleared";
    private static final String CASH = "cash";
    private static final String HEALTH = "health";
    private static final String ENEMIES_KILLED = "enemiesKilled";
    private static final String ALLIES_SAVED = "alliesSaved";
    private static final String MONEY_EARNED = "moneyEarned";
    private static final String TOWER = "tower";
    private static final String ACTIVE = "active";
    private static final String HELD = "held";
    private static final String COMMENT = "#";

    private static final int HEADER_WORDS = 2;
    private static final int PAIR_WORDS = 2;
    private static final int TOWER_WORDS = 7;
    private static final int TYPE_WORD = 1;
    private static final int X_WORD = 2;
    private static final int Y_WORD = 3;
    private static final int LEVEL_WORD = 4;
    private static final int ACTIVE_WORD = 5;
    private static final int MODE_WORD = 6;

    private static final List<String> NUMBER_NAMES = List.of(
            WAVES_CLEARED, CASH, HEALTH, ENEMIES_KILLED, ALLIES_SAVED, MONEY_EARNED);

    private SaveFormat() {
    }


    /**
     * Writes a save as text.
     *
     * @param data the save; must not be null
     * @return the save as text, ending in a newline, never null
     * @throws NullPointerException if data is null
     */
    public static String write(final SaveData data) {
        Objects.requireNonNull(data, "data must not be null");
        final StringBuilder text = new StringBuilder();
        line(text, MAGIC, VERSION);
        line(text, WAVE_SET, data.waveSetId());
        line(text, WAVES_CLEARED, data.wavesCleared());
        line(text, CASH, data.cash());
        line(text, HEALTH, data.health());
        line(text, ENEMIES_KILLED, data.enemiesKilled());
        line(text, ALLIES_SAVED, data.alliesSaved());
        line(text, MONEY_EARNED, data.moneyEarned());
        for (final SaveData.TowerSave tower : data.towers()) {
            text.append(TOWER).append(' ')
                    .append(tower.type().name()).append(' ')
                    .append(tower.x()).append(' ')
                    .append(tower.y()).append(' ')
                    .append(tower.level()).append(' ')
                    .append(tower.active() ? ACTIVE : HELD).append(' ')
                    .append(tower.mode().name()).append('\n');
        }
        return text.toString();
    }


    /**
     * Reads a save from text written by {@link #write(SaveData)}, or by hand
     * in the same format.
     *
     * @param text the save's text; must not be null
     * @return the save, never null
     * @throws CorruptSaveException if the text is not a save, is a newer
     *                              version, has a line it doesn't understand,
     *                              or is missing or repeats a value
     * @throws NullPointerException if text is null
     */
    public static SaveData read(final String text) throws CorruptSaveException {
        Objects.requireNonNull(text, "text must not be null");
        final List<String> lines = meaningfulLines(text);
        if (lines.isEmpty()) {
            throw new CorruptSaveException("The save is empty.");
        }
        readHeader(lines.get(0));

        String waveSetId = null;
        final Map<String, Integer> numbers = new LinkedHashMap<>();
        final List<SaveData.TowerSave> towers = new ArrayList<>();
        for (final String line : lines.subList(1, lines.size())) {
            final String[] words = line.split("\\s+");
            if (TOWER.equals(words[0])) {
                towers.add(readTower(words, line));
            } else if (WAVE_SET.equals(words[0])) {
                if (waveSetId != null) {
                    throw new CorruptSaveException("The wave set is given twice.");
                }
                waveSetId = readPair(words, line);
            } else if (NUMBER_NAMES.contains(words[0])) {
                if (numbers.containsKey(words[0])) {
                    throw new CorruptSaveException("\"" + words[0] + "\" is given twice.");
                }
                numbers.put(words[0], parseNumber(readPair(words, line), line));
            } else {
                throw new CorruptSaveException("Unknown line: \"" + line + "\"");
            }
        }

        if (waveSetId == null) {
            throw new CorruptSaveException("The save doesn't name its wave set.");
        }
        for (final String name : NUMBER_NAMES) {
            if (!numbers.containsKey(name)) {
                throw new CorruptSaveException("The save is missing \"" + name + "\".");
            }
        }
        try {
            return new SaveData(waveSetId,
                    numbers.get(WAVES_CLEARED),
                    numbers.get(CASH),
                    numbers.get(HEALTH),
                    numbers.get(ENEMIES_KILLED),
                    numbers.get(ALLIES_SAVED),
                    numbers.get(MONEY_EARNED),
                    towers);
        } catch (final IllegalArgumentException e) {
            throw new CorruptSaveException("The save has an impossible value: " + e.getMessage(), e);
        }
    }


    private static void line(final StringBuilder text, final String name, final Object value) {
        text.append(name).append(' ').append(value).append('\n');
    }


    private static List<String> meaningfulLines(final String text) {
        final List<String> lines = new ArrayList<>();
        for (final String line : text.split("\\R")) {
            final String trimmed = line.strip();
            if (!trimmed.isEmpty() && !trimmed.startsWith(COMMENT)) {
                lines.add(trimmed);
            }
        }
        return lines;
    }


    private static void readHeader(final String header) throws CorruptSaveException {
        final String[] words = header.split("\\s+");
        if (words.length != HEADER_WORDS || !MAGIC.equals(words[0])) {
            throw new CorruptSaveException("This is not a tower defence save.");
        }
        final int version = parseNumber(words[1], header);
        if (version > VERSION) {
            throw new CorruptSaveException("The save is version " + version
                    + ", but this game only reads up to version " + VERSION + ".");
        }
        if (version < 1) {
            throw new CorruptSaveException("The save has an impossible version, " + version + ".");
        }
    }


    private static String readPair(final String[] words, final String line) throws CorruptSaveException {
        if (words.length != PAIR_WORDS) {
            throw new CorruptSaveException("Expected a name and one value: \"" + line + "\"");
        }
        return words[1];
    }


    private static SaveData.TowerSave readTower(final String[] words, final String line)
            throws CorruptSaveException {
        if (words.length != TOWER_WORDS) {
            throw new CorruptSaveException(
                    "Expected \"tower TYPE x y level active|held MODE\": \"" + line + "\"");
        }
        final TowerType type;
        try {
            type = TowerType.valueOf(words[TYPE_WORD]);
        } catch (final IllegalArgumentException e) {
            throw new CorruptSaveException("Unknown tower type: \"" + line + "\"", e);
        }
        final TargetMode mode;
        try {
            mode = TargetMode.valueOf(words[MODE_WORD]);
        } catch (final IllegalArgumentException e) {
            throw new CorruptSaveException("Unknown targeting mode: \"" + line + "\"", e);
        }
        final boolean active;
        if (ACTIVE.equals(words[ACTIVE_WORD])) {
            active = true;
        } else if (HELD.equals(words[ACTIVE_WORD])) {
            active = false;
        } else {
            throw new CorruptSaveException("A tower must be \"active\" or \"held\": \"" + line + "\"");
        }
        try {
            return new SaveData.TowerSave(type,
                    parseNumber(words[X_WORD], line),
                    parseNumber(words[Y_WORD], line),
                    parseNumber(words[LEVEL_WORD], line),
                    active,
                    mode);
        } catch (final IllegalArgumentException e) {
            throw new CorruptSaveException("Impossible tower: \"" + line + "\": " + e.getMessage(), e);
        }
    }


    private static int parseNumber(final String word, final String line) throws CorruptSaveException {
        try {
            return Integer.parseInt(word);
        } catch (final NumberFormatException e) {
            throw new CorruptSaveException("Expected a whole number, got \"" + word + "\" in \"" + line + "\"", e);
        }
    }
}
