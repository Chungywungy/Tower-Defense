package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the pieces under the save system: {@link Json}, {@link WaveLoader},
 * {@link RunState} and resuming a run with {@link Game#resume}.
 *
 * @author Fawaz
 * @version 2026
 */
class PersistenceModelTest {

    private static final int NEVER_MS = 1_000_000;

    private static Wave idleWave() {
        return new Wave(List.of(new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, NEVER_MS)));
    }

    private static GameMap map() {
        return GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0});
    }


    // ---- Json ----

    @Test
    void jsonReadsWhatItWrites() {
        final Map<String, Object> original = Map.of("name", "gate \"A\"", "count", 3L, "on", true,
                "tile", List.of(1L, 2L), "items", List.of(Map.of("x", -4L)));

        assertEquals(original, Json.parse(Json.write(original)));
    }

    @Test
    void jsonRejectsBrokenText() {
        assertThrows(IllegalArgumentException.class, () -> Json.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{ \"a\": 1"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{ \"a\": 1 } extra"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{ a: 1 }"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{ \"a\": 1, \"a\": 2 }"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("[1.5]"));
    }

    @Test
    void jsonErrorsSayWhichLine() {
        final IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> Json.parse("{\n  \"a\": 1,\n  oops\n}"));

        assertTrue(error.getMessage().contains("line 3"), error.getMessage());
    }


    // ---- WaveLoader ----

    @Test
    void theShippedWaveFileLoads() throws SaveLoadException {
        final List<Wave> waves = WaveLoader.loadResource(WaveLoader.DEFAULT_RESOURCE);

        assertTrue(waves.size() > 0);
    }

    @Test
    void waveFileEntriesBecomeWaves() throws SaveLoadException {
        final List<Wave> waves = WaveLoader.parse("{ \"waves\": [ [ "
                + "{ \"type\": \"INTRUDER\", \"speed\": \"FAST\", \"hp\": 6, \"delayMs\": 1500 } ] ] }");

        assertEquals(List.of(new Wave(List.of(new SpawnEntry(PersonType.INTRUDER, Speed.FAST, 6, 1500)))), waves);
    }

    @Test
    void aMissingWaveFileIsAnError() {
        assertThrows(SaveLoadException.class, () -> WaveLoader.loadResource("/waves/nope.json"));
    }

    @Test
    void aDamagedWaveFileIsAnError() {
        assertThrows(SaveLoadException.class, () -> WaveLoader.parse(""));
        assertThrows(SaveLoadException.class, () -> WaveLoader.parse("{ \"waves\": [] }"));
        assertThrows(SaveLoadException.class, () -> WaveLoader.parse("{ \"waves\": [ [] ] }"));
        final SaveLoadException error = assertThrows(SaveLoadException.class, () -> WaveLoader.parse(
                "{ \"waves\": [ [ { \"type\": \"ALLY\", \"speed\": \"WARP\", \"hp\": 6, \"delayMs\": 0 } ] ] }"));
        assertTrue(error.getMessage().contains("wave 1, person 1"), error.getMessage());
    }


    // ---- saving and resuming a run ----

    @Test
    void aSnapshotRecordsTheGame() {
        final GameMap map = map();
        final Game game = new Game(map, List.of(idleWave()));
        assertTrue(game.placeTower(TowerType.ATTACKER, map.getTile(3, 1)));
        game.tick(0.1);

        final RunState run = RunState.of(game);

        assertEquals(1, run.wave());
        assertEquals(game.getCash(), run.cash());
        assertEquals(List.of(new RunState.TowerState(TowerType.ATTACKER, 3, 1, 1, true)),
                run.towers());
    }

    @Test
    void resumingRestoresTheRunAndItsTowers() {
        final GameMap map = map();
        final RunState saved = new RunState(2, 40, 85, 3, 5, 100, List.of(
                new RunState.TowerState(TowerType.ATTACKER, 3, 1, 2, false)));

        final Game game = Game.resume(map, List.of(idleWave(), idleWave()), saved);

        assertEquals(40, game.getCash());
        assertEquals(85, game.getHealth());
        assertEquals(3, game.getEnemiesKilled());
        assertEquals(5, game.getAlliesSaved());
        assertEquals(100, game.getMoneyEarned());
        final Tower tower = (Tower) game.getEntities().get(0);
        assertEquals(2, tower.getLevel());
        assertEquals(false, tower.isActive());
        assertTrue(map.getTile(3, 1).isOccupied());
    }

    @Test
    void aResumedRunRestartsTheSavedWaveOnTheFirstTick() {
        final List<Integer> started = new ArrayList<>();
        final Game game = Game.resume(map(), List.of(idleWave(), idleWave(), idleWave()),
                new RunState(2, 0, 10, 0, 0, 0, List.of()));
        game.addListener(new GameListener() {
            @Override
            public void onCashChanged(final int cash) {
            }

            @Override
            public void onHealthChanged(final int health) {
            }

            @Override
            public void onGameOver() {
            }

            @Override
            public void onWaveStarted(final int wave) {
                started.add(wave);
            }
        });

        game.tick(0.1);

        assertEquals(2, game.getWave());
        assertEquals(List.of(2), started);
    }

    @Test
    void aSavedRunThatDoesNotFitIsRejected() {
        final List<Wave> oneWave = List.of(idleWave());
        assertThrows(IllegalArgumentException.class, () ->
                Game.resume(map(), oneWave, new RunState(5, 0, 10, 0, 0, 0, List.of())));
        assertThrows(IllegalArgumentException.class, () -> Game.resume(map(), oneWave,
                new RunState(1, 0, 10, 0, 0, 0, List.of(
                        new RunState.TowerState(TowerType.SCANNER, 4, 0, 1, true)))));
        assertThrows(IllegalArgumentException.class, () -> Game.resume(map(), oneWave,
                new RunState(1, 0, 10, 0, 0, 0, List.of(
                        new RunState.TowerState(TowerType.SCANNER, 40, 1, 1, true)))));
        final RunState.TowerState tower = new RunState.TowerState(TowerType.SCANNER, 4, 1, 1, true);
        assertThrows(IllegalArgumentException.class, () -> Game.resume(map(), oneWave,
                new RunState(1, 0, 10, 0, 0, 0, List.of(tower, tower))));
    }

    @Test
    void lifetimeStatsAddAFinishedRun() {
        final Game game = Game.resume(map(), List.of(idleWave()), new RunState(1, 0, 10, 3, 5, 100, List.of()));

        assertEquals(new LifetimeStats(4, 7, 103), new LifetimeStats(1, 2, 3).plus(game));
    }
}
