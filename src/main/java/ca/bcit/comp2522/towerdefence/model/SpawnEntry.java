package ca.bcit.comp2522.towerdefence.model;

import java.util.Objects;

/**
 * Describes one person a wave will spawn, and when.
 *
 * <p>Entries are immutable. The delay is measured from the start of the
 * wave the entry belongs to, not from the previous entry.
 *
 * @author Fawaz
 * @version 2026
 */
public final class SpawnEntry {

    private final PersonType type;
    private final Speed speed;
    private final int hp;
    private final int delayMs;

    /**
     * Constructs an entry describing one person to spawn.
     *
     * @param type    whether the person is an ally or an intruder; must not be null
     * @param speed   how fast the person walks; must not be null
     * @param hp      the person's starting hit points; must be positive
     * @param delayMs the time after the start of the wave at which the person
     *                spawns, in milliseconds; must not be negative
     * @throws IllegalArgumentException if hp is not positive or delayMs is negative
     * @throws NullPointerException     if type or speed is null
     */
    public SpawnEntry(final PersonType type, final Speed speed, final int hp, final int delayMs) {
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.speed = Objects.requireNonNull(speed, "speed must not be null");
        if (hp <= 0) {
            throw new IllegalArgumentException("hp must be positive, got " + hp);
        }
        if (delayMs < 0) {
            throw new IllegalArgumentException("delayMs must not be negative, got " + delayMs);
        }
        this.hp = hp;
        this.delayMs = delayMs;
    }


    /**
     * Returns the type of person to spawn.
     *
     * @return the type of person to spawn, ALLY or INTRUDER, never null
     */
    public PersonType getType() {
        return type;
    }


    /**
     * Returns the speed of the person to spawn.
     *
     * @return the speed of the person to spawn, SLOW, NORMAL, or FAST, never null
     */
    public Speed getSpeed() {
        return speed;
    }


    /**
     * Returns the total hp of the person to spawn.
     *
     * @return the total hp of the person to spawn, always positive
     */
    public int getHp() {
        return hp;
    }


    /**
     * Returns the spawn time of the person counting from the beginning of the wave.
     *
     * @return the spawn time of the person counting from the beginning of the wave in milliseconds
     */
    public int getDelayMs() {
        return delayMs;
    }


    /**
     * Indicates whether another object is a SpawnEntry with the same type, speed, hp, and delayMs.
     *
     * @param other the reference object with which to compare.
     * @return true if other is a SpawnEntry with the same type, speed, hp, and delayMs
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
        final SpawnEntry that = (SpawnEntry) other;
        return this.type == that.type && this.speed == that.speed
                && this.hp == that.hp && this.delayMs == that.delayMs;
    }


    /**
     * Returns a hash code consistent with {@code equals}, based on type, speed, hp, and delayMs.
     *
     * @return a hash code for this SpawnEntry
     */
    @Override
    public int hashCode() {
        return Objects.hash(type, speed, hp, delayMs);
    }


    /**
     * Returns a string describing this SpawnEntry.
     *
     * @return a string in the form of {@code SpawnEntry[type=ALLY, speed=SLOW, hp=2, delayMs=5]}
     */
    @Override
    public String toString() {
        return "SpawnEntry[type=" + type + ", speed=" + speed + ", hp=" + hp + ", delayMs=" + delayMs + "]";
    }
}
