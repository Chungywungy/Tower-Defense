package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for saving a {@link Game} at the start of a wave with
 * {@link RunState#of(GameState)} and carrying on with
 * {@link Game#resume(GameMap, List, RunState)}.
 *
 * <p>The map is a straight path along row 0 with two buildable rows below.
 * Each of the three waves has one fast ally, who crosses the path in a few
 * one-second ticks. With one-second ticks, tick 1 starts the first wave.
 * A resumed game restarts its saved wave on its first tick, so tests tick
 * it once before comparing it with the game it was saved from.
 *
 * @author Jake
 * @author Fawaz
 * @version 2026
 */
class GameResumeTest {

    private static final double TICK = 1.0;
    private static final int CLEAR_TICKS = 5;

    private static GameMap freshMap() {
        return GameMap.fromWaypoints(4, 3, new int[]{0, 0}, new int[]{3, 0});
    }

    private static List<Wave> waves() {
        final Wave wave = new Wave(List.of(new SpawnEntry(PersonType.ALLY, Speed.FAST, 10, 0)));
        return List.of(wave, wave, wave);
    }

    private static void tick(final Game game, final int times) {
        for (int i = 0; i < times; i++) {
            game.tick(TICK);
        }
    }

    private static Tower towerAt(final Game game, final int x, final int y) {
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Tower tower && (int) tower.getX() == x && (int) tower.getY() == y) {
                return tower;
            }
        }
        throw new AssertionError("No tower at (" + x + ", " + y + ")");
    }


    @Test
    void aSnapshotRecordsTheTowersTheirLevelsAndWhetherTheyAreHeld() {
        final Game game = new Game(freshMap(), waves());
        game.placeTower(TowerType.ATTACKER, game.getMap().getTile(1, 1));
        game.tick(TICK);
        game.upgradeTower(towerAt(game, 1, 1));
        game.setActive(towerAt(game, 1, 1), false);

        final RunState run = RunState.of(game);

        assertEquals(1, run.wave());
        assertEquals(List.of(new RunState.TowerState(TowerType.ATTACKER, 1, 1, 2, false)), run.towers());
    }

    @Test
    void aFinishedGameCannotBeSaved() {
        final Game game = new Game(freshMap(), List.of(waves().get(0)));
        tick(game, CLEAR_TICKS);
        assertTrue(game.isGameOver());

        assertThrows(IllegalArgumentException.class, () -> RunState.of(game));
    }

    @Test
    void resumingGivesBackTheSameRun() {
        final Game game = new Game(freshMap(), waves());
        game.placeTower(TowerType.ATTACKER, game.getMap().getTile(1, 1));
        tick(game, CLEAR_TICKS + 1);
        assertEquals(2, game.getWave());
        game.placeTower(TowerType.SCANNER, game.getMap().getTile(2, 2));
        game.upgradeTower(towerAt(game, 1, 1));
        final RunState run = RunState.of(game);

        final Game resumed = Game.resume(freshMap(), waves(), run);
        resumed.tick(0.0);

        assertEquals(run, RunState.of(resumed));
        assertEquals(game.getCash(), resumed.getCash());
        assertEquals(game.getMoneyEarned(), resumed.getMoneyEarned());
        assertEquals(game.getAlliesSaved(), resumed.getAlliesSaved());
    }

    @Test
    void resumedTowersHaveTheirUpgradedStatsAndOccupyTheirTiles() {
        final Game original = new Game(freshMap(), waves());
        original.placeTower(TowerType.ATTACKER, original.getMap().getTile(1, 1));
        final Tower upgraded = towerAt(original, 1, 1);
        original.upgradeTower(upgraded);
        original.tick(TICK);

        final Game resumed = Game.resume(freshMap(), waves(), RunState.of(original));
        final Tower tower = towerAt(resumed, 1, 1);

        assertEquals(2, tower.getLevel());
        assertEquals(upgraded.getRange(), tower.getRange());
        assertEquals(upgraded.getFireInterval(), tower.getFireInterval());
        assertEquals(((AttackTower) upgraded).getDamage(), ((AttackTower) tower).getDamage());
        assertTrue(resumed.getMap().getTile(1, 1).isOccupied());
        assertEquals(PlacementResult.OCCUPIED,
                resumed.canPlace(TowerType.SCANNER, resumed.getMap().getTile(1, 1)));
    }

    @Test
    void resumingDoesNotChargeForTheTowers() {
        final RunState run = new RunState(1, 7, 100, 0, 0, 0,
                List.of(new RunState.TowerState(TowerType.ATTACKER, 1, 1, 3, true)));

        final Game resumed = Game.resume(freshMap(), waves(), run);

        assertEquals(7, resumed.getCash());
        assertEquals(3, towerAt(resumed, 1, 1).getLevel());
    }

    @Test
    void aResumedRunPlaysOnFromItsSavedWaveToTheEnd() {
        final Game game = new Game(freshMap(), waves());
        tick(game, CLEAR_TICKS + 1);
        assertEquals(2, game.getWave());
        final Game resumed = Game.resume(freshMap(), waves(), RunState.of(game));

        tick(resumed, 3 * CLEAR_TICKS);

        assertTrue(resumed.isVictory());
        assertEquals(3, resumed.getAlliesSaved());
    }

    @Test
    void aRunThatDoesNotFitTheMapOrTheWavesIsRefused() {
        final RunState.TowerState onPath = new RunState.TowerState(TowerType.ATTACKER, 1, 0, 1, true);
        final RunState.TowerState here = new RunState.TowerState(TowerType.ATTACKER, 1, 1, 1, true);
        final RunState.TowerState offMap = new RunState.TowerState(TowerType.ATTACKER, 9, 9, 1, true);

        assertThrows(IllegalArgumentException.class,
                () -> Game.resume(freshMap(), waves(), new RunState(1, 0, 1, 0, 0, 0, List.of(onPath))));
        assertThrows(IllegalArgumentException.class,
                () -> Game.resume(freshMap(), waves(), new RunState(1, 0, 1, 0, 0, 0, List.of(here, here))));
        assertThrows(IllegalArgumentException.class,
                () -> Game.resume(freshMap(), waves(), new RunState(1, 0, 1, 0, 0, 0, List.of(offMap))));
        assertThrows(IllegalArgumentException.class,
                () -> Game.resume(freshMap(), waves(), new RunState(4, 0, 1, 0, 0, 0, List.of())));
    }

    @Test
    void resumeRejectsNull() {
        final RunState run = new RunState(1, 0, 1, 0, 0, 0, List.of());

        assertThrows(NullPointerException.class, () -> Game.resume(freshMap(), waves(), null));
        assertThrows(NullPointerException.class, () -> Game.resume(null, waves(), run));
        assertThrows(NullPointerException.class, () -> Game.resume(freshMap(), null, run));
    }

    @Test
    void aRunSurvivesTheSaveFile() throws IOException, SaveLoadException {
        final Game game = new Game(freshMap(), waves());
        game.placeTower(TowerType.ATTACKER, game.getMap().getTile(1, 1));
        game.setActive(towerAt(game, 1, 1), false);
        tick(game, CLEAR_TICKS + 1);
        final Path folder = Files.createTempDirectory("game-resume-test");
        final SaveManager saves = new SaveManager(folder);

        saves.saveRun(RunState.of(game));
        final Game resumed = Game.resume(freshMap(), waves(), saves.loadRun().orElseThrow());
        resumed.tick(0.0);

        assertEquals(RunState.of(game), RunState.of(resumed));
        assertFalse(towerAt(resumed, 1, 1).isActive());
    }
}