package ca.bcit.comp2522.towerdefence.model;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * A group of people that spawn together, described by a list of entries.
 *
 * <p>Waves are immutable. The entries are kept sorted by spawn delay, with
 * entries that share a delay staying in the order they were given, so a
 * spawner can walk the list from the front and stop at the first entry that
 * is not due yet.
 *
 * @author Fawaz
 * @version 2026
 */
public final class Wave {

    private final List<SpawnEntry> entries;

    /**
     * Constructs a wave consisting of people that spawn together in a list of entries.
     *
     * @param entries the people to spawn; must not be null or empty, and must not contain null
     * @throws IllegalArgumentException if entries is empty
     * @throws NullPointerException if entries is null or contains null
     */
    public Wave(final List<SpawnEntry> entries) {
        Objects.requireNonNull(entries, "entries must not be null");
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("A wave must contain at least one entry.");
        }
        for (final SpawnEntry entry : entries) {
            Objects.requireNonNull(entry, "entries must not contain null");
        }
        this.entries = entries.stream().sorted(Comparator.comparingInt(SpawnEntry::getDelayMs)).toList();
    }

    /**
     * Returns this wave's entries, sorted by spawn delay.
     *
     * @return an unmodifiable list of the entries, never null or empty
     */
    public List<SpawnEntry> getEntries() {
        return entries;
    }


    /**
     * Indicates whether another object is a Wave with the same list of entries.
     *
     * @param other the reference object with which to compare.
     * @return true if other is a Wave with the same list of entries
     */
    @Override
    public boolean equals(final Object other) {
        if (other == null) {
            return false;
        }
        if (this == other) {
            return true;
        }
        if (getClass() != other.getClass()) {
            return false;
        }
        final Wave that = (Wave) other;
        return this.entries.equals(that.entries);
    }


    /**
     * Returns a hash code consistent with {@code equals}, based on the list of entries.
     *
     * @return a hash code for this Wave
     */
    @Override
    public int hashCode() {
        return Objects.hash(entries);
    }


    /**
     * Returns a string describing this Wave.
     *
     * @return a string in the form of {@code Wave[entries]}
     */
    @Override
    public String toString() {
        return "Wave" + entries;
    }
}
