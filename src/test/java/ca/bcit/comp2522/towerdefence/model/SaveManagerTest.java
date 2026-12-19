package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link SaveManager}: the round trips, the first launch, and every
 * way a save file can be broken.
 *
 * <p>Each test works in its own new temporary folder.
 *
 * @author Fawaz
 * @version 2026
 */
class SaveManagerTest {

    private static final RunState RUN = new RunState(2, 40, 85, 3, 5, 100, List.of(
            new RunState.TowerState(TowerType.ATTACKER, 3, 2, 2, true),
            new RunState.TowerState(TowerType.SCANNER, 6, 0, 1, false)));


    private static Path newFolder() throws IOException {
        return Files.createTempDirectory("tower-defence-test");
    }

    private static SaveManager freshSaves() throws Exception {
        final SaveManager saves = new SaveManager(newFolder().resolve("saves"));
        assertTrue(saves.createDefaultsIfFirstLaunch());
        return saves;
    }

    private static void overwrite(final SaveManager saves, final String file, final String text) throws IOException {
        Files.writeString(saves.getDirectory().resolve(file), text, StandardCharsets.UTF_8);
    }

    private static String loadError(final SaveManager saves, final String file) {
        final SaveLoadException error = assertThrows(SaveLoadException.class, () -> {
            if (file.equals(SaveManager.STATS_FILE)) {
                saves.loadStats();
            } else {
                saves.loadRun();
            }
        });
        assertTrue(error.getMessage().contains(file), "message should name the file: " + error.getMessage());
        return error.getMessage();
    }


    // ---- first launch and defaults ----

    @Test
    void firstLaunchCreatesDefaultFiles() throws Exception {
        final SaveManager saves = freshSaves();

        assertEquals(LifetimeStats.NONE, saves.loadStats());
        assertEquals(Optional.empty(), saves.loadRun());
    }

    @Test
    void laterLaunchesLeaveExistingFilesAlone() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveStats(new LifetimeStats(1, 2, 3));

        assertFalse(saves.createDefaultsIfFirstLaunch());

        assertEquals(new LifetimeStats(1, 2, 3), saves.loadStats());
    }

    @Test
    void aFileMissingAfterTheFirstLaunchIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        Files.delete(saves.getDirectory().resolve(SaveManager.STATS_FILE));

        assertFalse(saves.createDefaultsIfFirstLaunch());
        assertTrue(loadError(saves, SaveManager.STATS_FILE).contains("missing"));
    }

    @Test
    void resetToDefaultsRepairsDamagedFiles() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.STATS_FILE, "nonsense");
        overwrite(saves, SaveManager.RUN_FILE, "");

        saves.resetToDefaults();

        assertEquals(LifetimeStats.NONE, saves.loadStats());
        assertEquals(Optional.empty(), saves.loadRun());
    }


    // ---- round trips ----

    @Test
    void statsSurviveASaveAndLoad() throws Exception {
        final SaveManager saves = freshSaves();
        final LifetimeStats stats = new LifetimeStats(42, 17, 1300);

        saves.saveStats(stats);

        assertEquals(stats, saves.loadStats());
    }

    @Test
    void aRunSurvivesASaveAndLoad() throws Exception {
        final SaveManager saves = freshSaves();

        saves.saveRun(RUN);

        assertEquals(Optional.of(RUN), saves.loadRun());
    }

    @Test
    void clearingTheRunLeavesNoRunInProgress() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);

        saves.clearRun();

        assertEquals(Optional.empty(), saves.loadRun());
    }

    @Test
    void noTemporaryFileIsLeftBehind() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);

        assertFalse(Files.exists(saves.getDirectory().resolve(SaveManager.RUN_FILE + ".tmp")));
    }


    // ---- broken files ----

    @Test
    void anEmptyFileIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.RUN_FILE, "   \n");

        assertTrue(loadError(saves, SaveManager.RUN_FILE).contains("empty"));
    }

    @Test
    void textThatIsNotJsonIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.STATS_FILE, "this is not a save file");

        assertTrue(loadError(saves, SaveManager.STATS_FILE).contains("damaged"));
    }

    @Test
    void jsonCutOffHalfwayIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.STATS_FILE, "{ \"enemiesKilled\": 4, \"alliesSaved\": ");

        loadError(saves, SaveManager.STATS_FILE);
    }

    @Test
    void aMissingKeyIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.STATS_FILE, "{ \"enemiesKilled\": 4, \"alliesSaved\": 2 }");

        assertTrue(loadError(saves, SaveManager.STATS_FILE).contains("moneyEarned"));
    }

    @Test
    void textWhereANumberBelongsIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.STATS_FILE,
                "{ \"enemiesKilled\": \"lots\", \"alliesSaved\": 2, \"moneyEarned\": 3 }");

        assertTrue(loadError(saves, SaveManager.STATS_FILE).contains("enemiesKilled"));
    }

    @Test
    void aNegativeValueIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);
        final Path run = saves.getDirectory().resolve(SaveManager.RUN_FILE);
        Files.writeString(run, Files.readString(run).replace("\"cash\": 40", "\"cash\": -40"));

        assertTrue(loadError(saves, SaveManager.RUN_FILE).contains("cash"));
    }

    @Test
    void zeroHealthIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);
        final Path run = saves.getDirectory().resolve(SaveManager.RUN_FILE);
        Files.writeString(run, Files.readString(run).replace("\"health\": 85", "\"health\": 0"));

        assertTrue(loadError(saves, SaveManager.RUN_FILE).contains("health"));
    }

    @Test
    void anUnknownTowerTypeIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);
        final Path run = saves.getDirectory().resolve(SaveManager.RUN_FILE);
        Files.writeString(run, Files.readString(run).replace("\"ATTACKER\"", "\"LASER\""));

        assertTrue(loadError(saves, SaveManager.RUN_FILE).contains("LASER"));
    }

    @Test
    void aTowerLevelPastTheMaximumIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);
        final Path run = saves.getDirectory().resolve(SaveManager.RUN_FILE);
        Files.writeString(run, Files.readString(run).replace("\"level\": 2", "\"level\": 99"));

        assertTrue(loadError(saves, SaveManager.RUN_FILE).contains("level"));
    }

    @Test
    void aBadTileIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        saves.saveRun(RUN);
        final Path run = saves.getDirectory().resolve(SaveManager.RUN_FILE);
        Files.writeString(run, Files.readString(run).replace("[3, 2]", "[3]"));

        assertTrue(loadError(saves, SaveManager.RUN_FILE).contains("tile"));
    }

    @Test
    void aFileThatIsNotAnObjectIsAnError() throws Exception {
        final SaveManager saves = freshSaves();
        overwrite(saves, SaveManager.RUN_FILE, "[1, 2, 3]");

        loadError(saves, SaveManager.RUN_FILE);
    }
}
