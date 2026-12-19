package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link WaveSpawner}.
 *
 * <p>Times are passed to {@code update} in seconds, and entry delays are in
 * milliseconds, so {@code update(0.6)} moves the wave clock forward by 600 ms.
 *
 * @author Fawaz
 * @version 2026
 */
class WaveSpawnerTest {

    private static final double POSITION_TOLERANCE = 1e-9;

    private final GameMap map = GameMap.createDefault();


    // ---- helpers ----

    private static SpawnEntry entry(final PersonType type, final int delayMs) {
        return new SpawnEntry(type, Speed.NORMAL, 10, delayMs);
    }

    private static Wave waveOf(final SpawnEntry... entries) {
        return new Wave(List.of(entries));
    }

    private WaveSpawner spawnerOf(final Wave... waves) {
        return new WaveSpawner(List.of(waves), map);
    }


    // ---- construction ----

    @Test
    void constructorRejectsNullWaves() {
        assertThrows(NullPointerException.class, () -> new WaveSpawner(null, map));
    }

    @Test
    void constructorRejectsNullMap() {
        assertThrows(NullPointerException.class,
                () -> new WaveSpawner(List.of(waveOf(entry(PersonType.ALLY, 0))), null));
    }

    @Test
    void constructorRejectsEmptyWaves() {
        assertThrows(IllegalArgumentException.class, () -> new WaveSpawner(List.of(), map));
    }

    @Test
    void constructorRejectsAWaveThatIsNull() {
        final List<Wave> waves = new ArrayList<>();
        waves.add(null);

        assertThrows(NullPointerException.class, () -> new WaveSpawner(waves, map));
    }

    @Test
    void laterChangesToTheSourceListDoNotAffectTheSpawner() {
        final List<Wave> source = new ArrayList<>(List.of(waveOf(entry(PersonType.ALLY, 0))));
        final WaveSpawner spawner = new WaveSpawner(source, map);

        source.add(waveOf(entry(PersonType.INTRUDER, 0)));

        assertEquals(1, spawner.getWaveCount());
    }


    // ---- initial state ----

    @Test
    void newSpawnerHasNotStartedAnyWave() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 0)));

        assertEquals(0, spawner.getWaveNumber());
        assertTrue(spawner.hasMoreWaves());
        assertFalse(spawner.isWaveFullySpawned());
    }

    @Test
    void getWaveCountReturnsTheTotalNumberOfWaves() {
        final WaveSpawner spawner = spawnerOf(
                waveOf(entry(PersonType.ALLY, 0)), waveOf(entry(PersonType.INTRUDER, 0)));

        assertEquals(2, spawner.getWaveCount());
    }

    @Test
    void nothingSpawnsBeforeAWaveIsStarted() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 0)));

        assertTrue(spawner.update(10.0).isEmpty());
        assertFalse(spawner.isWaveFullySpawned());
    }


    // ---- starting waves ----

    @Test
    void startNextWaveStartsTheFirstWave() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 0)));

        assertTrue(spawner.startNextWave());

        assertEquals(1, spawner.getWaveNumber());
    }

    @Test
    void startNextWaveWhileTheCurrentWaveIsStillSpawningThrows() {
        final WaveSpawner spawner = spawnerOf(
                waveOf(entry(PersonType.ALLY, 500)), waveOf(entry(PersonType.ALLY, 0)));
        spawner.startNextWave();

        assertThrows(IllegalStateException.class, () -> spawner.startNextWave());
    }

    @Test
    void startNextWaveReturnsFalseOnceEveryWaveHasBeenPlayed() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 0)));
        spawner.startNextWave();
        spawner.update(1.0);

        assertFalse(spawner.hasMoreWaves());
        assertFalse(spawner.startNextWave());
        assertEquals(1, spawner.getWaveNumber());
    }

    @Test
    void startingTheNextWaveResetsTheClock() {
        final WaveSpawner spawner = spawnerOf(
                waveOf(entry(PersonType.ALLY, 0)), waveOf(entry(PersonType.INTRUDER, 500)));
        spawner.startNextWave();
        spawner.update(1.0);
        spawner.startNextWave();

        assertTrue(spawner.update(0.4).isEmpty());
        assertEquals(1, spawner.update(0.2).size());
        assertEquals(2, spawner.getWaveNumber());
    }


    // ---- spawning on schedule ----

    @Test
    void personWithZeroDelaySpawnsOnTheFirstUpdate() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 0)));
        spawner.startNextWave();

        assertEquals(1, spawner.update(0.0).size());
    }

    @Test
    void nobodySpawnsBeforeTheirDelayHasPassed() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 500)));
        spawner.startNextWave();

        assertTrue(spawner.update(0.4).isEmpty());
        assertEquals(1, spawner.update(0.2).size());
    }

    @Test
    void aLargeTimeStepSpawnsSeveralPeopleInTheOrderTheyWereDue() {
        final WaveSpawner spawner = spawnerOf(waveOf(
                entry(PersonType.INTRUDER, 300),
                entry(PersonType.ALLY, 100),
                entry(PersonType.INTRUDER, 200)));
        spawner.startNextWave();

        final List<Person> spawned = spawner.update(1.0);

        assertEquals(3, spawned.size());
        assertEquals(PersonType.ALLY, spawned.get(0).getType());
        assertEquals(PersonType.INTRUDER, spawned.get(1).getType());
        assertEquals(PersonType.INTRUDER, spawned.get(2).getType());
    }

    @Test
    void eachEntrySpawnsExactlyOnce() {
        final WaveSpawner spawner = spawnerOf(waveOf(
                entry(PersonType.ALLY, 0), entry(PersonType.ALLY, 100)));
        spawner.startNextWave();

        assertEquals(2, spawner.update(1.0).size());
        assertTrue(spawner.update(1.0).isEmpty());
        assertTrue(spawner.update(1.0).isEmpty());
    }

    @Test
    void delaysAreMeasuredFromTheStartOfTheWaveNotFromThePreviousEntry() {
        final WaveSpawner spawner = spawnerOf(waveOf(
                entry(PersonType.ALLY, 400), entry(PersonType.ALLY, 500)));
        spawner.startNextWave();

        assertEquals(1, spawner.update(0.45).size());
        assertEquals(1, spawner.update(0.1).size());
    }

    @Test
    void spawnedPersonMatchesItsEntryAndStandsOnTheStartTile() {
        final WaveSpawner spawner = spawnerOf(
                waveOf(new SpawnEntry(PersonType.INTRUDER, Speed.FAST, 7, 0)));
        spawner.startNextWave();

        final Person person = spawner.update(0.0).get(0);

        assertEquals(PersonType.INTRUDER, person.getType());
        assertEquals(Speed.FAST, person.getSpeed());
        assertEquals(7, person.getHp());
        assertEquals(GameMap.centerX(map.getStartTile()), person.getX(), POSITION_TOLERANCE);
        assertEquals(GameMap.centerY(map.getStartTile()), person.getY(), POSITION_TOLERANCE);
    }

    @Test
    void waveIsNotFullySpawnedUntilItsLastEntryHasSpawned() {
        final WaveSpawner spawner = spawnerOf(waveOf(
                entry(PersonType.ALLY, 0), entry(PersonType.ALLY, 1000)));
        spawner.startNextWave();

        spawner.update(0.5);
        assertFalse(spawner.isWaveFullySpawned());

        spawner.update(0.6);
        assertTrue(spawner.isWaveFullySpawned());
    }

    @Test
    void updateRejectsNegativeAndNonFiniteTimeSteps() {
        final WaveSpawner spawner = spawnerOf(waveOf(entry(PersonType.ALLY, 0)));
        spawner.startNextWave();

        assertThrows(IllegalArgumentException.class, () -> spawner.update(-0.1));
        assertThrows(IllegalArgumentException.class, () -> spawner.update(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> spawner.update(Double.POSITIVE_INFINITY));
    }
}
