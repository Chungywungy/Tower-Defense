package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Spawns the people of each wave on schedule.
 *
 * <p>The spawner holds a list of waves and plays them one at a time. It does
 * nothing until {@code Game} calls {@link #startNextWave()}, because only
 * {@code Game} knows whether the previous wave's people are still alive.
 * Once a wave is started, each call to {@link #update(double)} returns the
 * people whose spawn delay has passed. A delay is measured from the start of
 * the wave, and every entry spawns exactly once.
 *
 * <p>The spawner owns the current wave number, so there is one source of
 * truth for it.
 *
 * @author Fawaz
 * @version 2026
 */
public final class WaveSpawner {

    private static final double MILLIS_PER_SECOND = 1000.0;
    private final List<Wave> waves;
    private final GameMap map;

    /** The 1-based number of the wave being played; 0 before the first wave starts. */
    private int waveNumber;

    /** Milliseconds since the current wave started. */
    private double elapsedMs;

    /** The index, in the current wave's entries, of the next person to spawn. */
    private int nextEntry;


    /**
     * Constructs a spawner that plays the given waves in order.
     *
     * @param waves the waves to play; must not be null or empty, and must not contain null
     * @param map   the map the spawned people walk on; must not be null
     * @throws IllegalArgumentException if waves is empty
     * @throws NullPointerException     if waves, a wave in it, or map is null
     */
    public WaveSpawner(final List<Wave> waves, final GameMap map) {
        Objects.requireNonNull(waves, "waves must not be null");
        Objects.requireNonNull(map, "map must not be null");
        if (waves.isEmpty()) {
            throw new IllegalArgumentException("There must be at least one wave.");
        }
        for (final Wave wave : waves) {
            Objects.requireNonNull(wave, "waves must not contain null");
        }
        this.waves = List.copyOf(waves);
        this.map = map;
        this.waveNumber = 0;
        this.elapsedMs = 0.0;
        this.nextEntry = 0;
    }


    /**
     * Starts the next wave, with its clock at zero.
     *
     * @return true if a wave was started, false if every wave has already been played
     * @throws IllegalStateException if the current wave has not finished spawning
     */
    public boolean startNextWave() {
        if (waveNumber > 0 && !isWaveFullySpawned()) {
            throw new IllegalStateException("Wave " + waveNumber + " has not finished spawning.");
        }
        if (!hasMoreWaves()) {
            return false;
        }
        waveNumber++;
        elapsedMs = 0.0;
        nextEntry = 0;
        return true;
    }


    /**
     * Sets the spawner up so that the next {@link #startNextWave()} starts the
     * given wave, for resuming a saved run. The waves before it count as
     * already played.
     *
     * @param waveNumber the wave to start next, from 1 to {@link #getWaveCount()}
     * @throws IllegalArgumentException if waveNumber is out of range
     * @throws IllegalStateException    if a wave has already been started
     */
    public void resumeAt(final int waveNumber) {
        if (waveNumber < 1 || waveNumber > waves.size()) {
            throw new IllegalArgumentException("wave must be from 1 to " + waves.size() + ", got " + waveNumber);
        }
        if (this.waveNumber != 0) {
            throw new IllegalStateException("Can't resume after a wave has started.");
        }
        this.waveNumber = waveNumber - 1;
        this.elapsedMs = 0.0;
        this.nextEntry = this.waveNumber == 0 ? 0 : currentWave().getEntries().size();
    }


    /**
     * Advances the current wave's clock and spawns everyone whose delay has passed.
     *
     * <p>If the time step is large enough to pass several delays, all of those
     * people are returned together, in the order they were due. Nothing is
     * spawned before a wave has been started or after it has finished spawning.
     *
     * @param deltaTime the time since the last update, in seconds; must not be negative
     * @return the new people spawned during this update, at the centre of the
     *         start tile; empty if there are none, never null
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    public List<Person> update(final double deltaTime) {
        validateDeltaTime(deltaTime);
        if (waveNumber == 0 || isWaveFullySpawned()) {
            return List.of();
        }

        elapsedMs += deltaTime * MILLIS_PER_SECOND;

        final List<SpawnEntry> entries = currentWave().getEntries();
        final List<Person> spawned = new ArrayList<>();
        while (nextEntry < entries.size() && entries.get(nextEntry).getDelayMs() <= elapsedMs) {
            final SpawnEntry entry = entries.get(nextEntry);
            spawned.add(new Person(entry.getType(), entry.getHp(), entry.getSpeed(), map));
            nextEntry++;
        }
        return spawned;
    }


    /**
     * Returns whether the current wave has spawned all of its people.
     *
     * @return true if a wave is in progress and every entry has spawned;
     *         false if no wave has started yet or some entries are still waiting
     */
    public boolean isWaveFullySpawned() {
        return waveNumber > 0 && nextEntry >= currentWave().getEntries().size();
    }


    /**
     * Returns whether there is at least one wave that has not been started.
     *
     * @return true if {@link #startNextWave()} would start a wave
     */
    public boolean hasMoreWaves() {
        return waveNumber < waves.size();
    }


    /**
     * Returns the number of the wave being played.
     *
     * @return the 1-based wave number, or 0 if no wave has started yet
     */
    public int getWaveNumber() {
        return waveNumber;
    }


    /**
     * Returns how many waves there are in total.
     *
     * @return the total number of waves, always positive
     */
    public int getWaveCount() {
        return waves.size();
    }


    private Wave currentWave() {
        return waves.get(waveNumber - 1);
    }


    private static void validateDeltaTime(final double deltaTime) {
        if (!Double.isFinite(deltaTime) || deltaTime < 0) {
            throw new IllegalArgumentException("deltaTime must be a finite, non-negative number, got " + deltaTime);
        }
    }
}