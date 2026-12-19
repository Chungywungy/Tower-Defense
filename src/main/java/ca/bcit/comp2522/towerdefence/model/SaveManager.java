package ca.bcit.comp2522.towerdefence.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Reads and writes the two save files: the lifetime stats and the run in progress.
 *
 * <p>Both are JSON files in one folder, by default {@code .tower-defence} in
 * the player's home folder. The first time the game runs, the folder doesn't
 * exist yet, so {@link #createDefaultsIfFirstLaunch()} creates it with default
 * files. After that, a file that is missing, empty, not valid JSON, or holding
 * values that make no sense (a missing key, text where a number belongs,
 * negative cash) is reported with a {@link SaveLoadException}. The UI shows
 * its message and calls {@link #resetToDefaults()}, so the game never crashes
 * on a bad save.
 *
 * <p>Files are written to a temporary file first and then moved into place,
 * so quitting halfway through a save can't leave a half-written file behind.
 *
 * <p>The lifetime stats file looks like this:
 * <pre>
 * { "enemiesKilled": 42, "alliesSaved": 17, "moneyEarned": 1300 }
 * </pre>
 * and the run file like this, or {@code { "inProgress": false }} when no run
 * is saved:
 * <pre>
 * {
 *   "inProgress": true,
 *   "wave": 2, "cash": 40, "health": 85,
 *   "enemiesKilled": 3, "alliesSaved": 5, "moneyEarned": 100,
 *   "towers": [
 *     { "type": "ATTACKER", "level": 2, "active": true, "tile": [3, 2] }
 *   ]
 * }
 * </pre>
 *
 * <p>Keys the game doesn't use are ignored, so a run file from an older
 * version that still has a tower {@code "mode"} loads fine.
 *
 * @author Fawaz
 * @version 2026
 */
public final class SaveManager {

    /** The lifetime stats file's name. */
    public static final String STATS_FILE = "stats.json";

    /** The run file's name. */
    public static final String RUN_FILE = "run.json";

    private static final String DEFAULT_FOLDER = ".tower-defence";

    private static final String IN_PROGRESS = "inProgress";
    private static final String WAVE = "wave";
    private static final String CASH = "cash";
    private static final String HEALTH = "health";
    private static final String ENEMIES_KILLED = "enemiesKilled";
    private static final String ALLIES_SAVED = "alliesSaved";
    private static final String MONEY_EARNED = "moneyEarned";
    private static final String TOWERS = "towers";
    private static final String TYPE = "type";
    private static final String LEVEL = "level";
    private static final String ACTIVE = "active";
    private static final String TILE = "tile";

    private final Path directory;


    /**
     * Constructs a save manager that keeps its files in the given folder.
     *
     * @param directory the folder; it need not exist yet; must not be null
     * @throws NullPointerException if directory is null
     */
    public SaveManager(final Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory must not be null");
    }


    /**
     * Returns the folder saves are kept in by default: {@code .tower-defence}
     * in the player's home folder.
     *
     * @return the default save folder
     */
    public static Path defaultDirectory() {
        return Path.of(System.getProperty("user.home"), DEFAULT_FOLDER);
    }


    /**
     * Returns the folder this manager keeps its files in.
     *
     * @return the save folder, never null
     */
    public Path getDirectory() {
        return directory;
    }


    /**
     * Creates the save folder with default files if this is the first launch,
     * that is, if the folder doesn't exist yet. Does nothing otherwise: a file
     * missing from an existing folder is an error, reported when it is loaded.
     *
     * @return true if this was the first launch and the defaults were created
     * @throws SaveLoadException if the folder or files can't be created
     */
    public boolean createDefaultsIfFirstLaunch() throws SaveLoadException {
        if (Files.isDirectory(directory)) {
            return false;
        }
        resetToDefaults();
        return true;
    }


    /**
     * Replaces both save files with defaults: no lifetime stats and no run in progress.
     *
     * @throws SaveLoadException if the folder or files can't be written
     */
    public void resetToDefaults() throws SaveLoadException {
        saveStats(LifetimeStats.NONE);
        clearRun();
    }


    /**
     * Loads the lifetime stats.
     *
     * @return the stats, never null
     * @throws SaveLoadException if the file is missing, empty, unreadable or damaged
     */
    public LifetimeStats loadStats() throws SaveLoadException {
        final Map<String, Object> stats = readObject(STATS_FILE);
        try {
            return new LifetimeStats(
                    JsonFields.integer(stats, ENEMIES_KILLED, 0, Integer.MAX_VALUE),
                    JsonFields.integer(stats, ALLIES_SAVED, 0, Integer.MAX_VALUE),
                    JsonFields.integer(stats, MONEY_EARNED, 0, Integer.MAX_VALUE));
        } catch (final IllegalArgumentException e) {
            throw damaged(STATS_FILE, e);
        }
    }


    /**
     * Saves the lifetime stats, replacing what was there.
     *
     * @param stats the stats to save; must not be null
     * @throws SaveLoadException    if the file can't be written
     * @throws NullPointerException if stats is null
     */
    public void saveStats(final LifetimeStats stats) throws SaveLoadException {
        Objects.requireNonNull(stats, "stats must not be null");
        final Map<String, Object> json = new LinkedHashMap<>();
        json.put(ENEMIES_KILLED, (long) stats.enemiesKilled());
        json.put(ALLIES_SAVED, (long) stats.alliesSaved());
        json.put(MONEY_EARNED, (long) stats.moneyEarned());
        write(STATS_FILE, json);
    }


    /**
     * Loads the saved run, if there is one.
     *
     * @return the saved run, or empty if no run is in progress
     * @throws SaveLoadException if the file is missing, empty, unreadable or damaged
     */
    public Optional<RunState> loadRun() throws SaveLoadException {
        final Map<String, Object> run = readObject(RUN_FILE);
        try {
            if (!JsonFields.bool(run, IN_PROGRESS)) {
                return Optional.empty();
            }
            final List<RunState.TowerState> towers = new ArrayList<>();
            final List<Object> towerList = JsonFields.array(run, TOWERS);
            for (int i = 0; i < towerList.size(); i++) {
                towers.add(readTower(JsonFields.object(towerList.get(i), "tower " + (i + 1))));
            }
            return Optional.of(new RunState(
                    JsonFields.integer(run, WAVE, 1, Integer.MAX_VALUE),
                    JsonFields.integer(run, CASH, 0, Integer.MAX_VALUE),
                    JsonFields.integer(run, HEALTH, 1, Integer.MAX_VALUE),
                    JsonFields.integer(run, ENEMIES_KILLED, 0, Integer.MAX_VALUE),
                    JsonFields.integer(run, ALLIES_SAVED, 0, Integer.MAX_VALUE),
                    JsonFields.integer(run, MONEY_EARNED, 0, Integer.MAX_VALUE),
                    towers));
        } catch (final IllegalArgumentException e) {
            throw damaged(RUN_FILE, e);
        }
    }


    /**
     * Saves a run, replacing any run saved before.
     *
     * @param run the run to save; must not be null
     * @throws SaveLoadException    if the file can't be written
     * @throws NullPointerException if run is null
     */
    public void saveRun(final RunState run) throws SaveLoadException {
        Objects.requireNonNull(run, "run must not be null");
        final List<Object> towers = new ArrayList<>();
        for (final RunState.TowerState tower : run.towers()) {
            final Map<String, Object> json = new LinkedHashMap<>();
            json.put(TYPE, tower.type().name());
            json.put(LEVEL, (long) tower.level());
                json.put(ACTIVE, tower.active());
            json.put(TILE, List.of((long) tower.x(), (long) tower.y()));
            towers.add(json);
        }

        final Map<String, Object> json = new LinkedHashMap<>();
        json.put(IN_PROGRESS, true);
        json.put(WAVE, (long) run.wave());
        json.put(CASH, (long) run.cash());
        json.put(HEALTH, (long) run.health());
        json.put(ENEMIES_KILLED, (long) run.enemiesKilled());
        json.put(ALLIES_SAVED, (long) run.alliesSaved());
        json.put(MONEY_EARNED, (long) run.moneyEarned());
        json.put(TOWERS, towers);
        write(RUN_FILE, json);
    }


    /**
     * Marks that no run is in progress, for when a run ends or a new one starts.
     *
     * @throws SaveLoadException if the file can't be written
     */
    public void clearRun() throws SaveLoadException {
        final Map<String, Object> json = new LinkedHashMap<>();
        json.put(IN_PROGRESS, false);
        write(RUN_FILE, json);
    }


    // ---- reading and writing files ----

    private static RunState.TowerState readTower(final Map<String, Object> tower) {
        final int[] tile = JsonFields.pair(tower, TILE);
        return new RunState.TowerState(
                JsonFields.constant(tower, TYPE, TowerType.class),
                tile[0],
                tile[1],
                JsonFields.integer(tower, LEVEL, 1, Tower.MAX_LEVEL),
                JsonFields.bool(tower, ACTIVE));
    }


    private Map<String, Object> readObject(final String fileName) throws SaveLoadException {
        final String text;
        try {
            text = Files.readString(directory.resolve(fileName), StandardCharsets.UTF_8);
        } catch (final NoSuchFileException e) {
            throw new SaveLoadException("Your save file " + fileName + " is missing.", e);
        } catch (final IOException e) {
            throw new SaveLoadException("Your save file " + fileName + " couldn't be read.", e);
        }
        if (text.isBlank()) {
            throw new SaveLoadException("Your save file " + fileName + " is empty.");
        }
        try {
            return JsonFields.object(Json.parse(text), "the file");
        } catch (final IllegalArgumentException e) {
            throw damaged(fileName, e);
        }
    }


    private void write(final String fileName, final Map<String, Object> json) throws SaveLoadException {
        final Path target = directory.resolve(fileName);
        final Path temporary = directory.resolve(fileName + ".tmp");
        try {
            Files.createDirectories(directory);
            Files.writeString(temporary, Json.write(json), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (final AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (final IOException e) {
            throw new SaveLoadException("Your save file " + fileName + " couldn't be written.", e);
        }
    }


    private static SaveLoadException damaged(final String fileName, final IllegalArgumentException cause) {
        return new SaveLoadException("Your save file " + fileName + " is damaged: " + cause.getMessage() + ".",
                cause);
    }
}