package ca.bcit.comp2522.towerdefence.model;

import java.util.List;

/**
 * Something that lives on the map and changes over time.
 *
 * <p>{@code Game} keeps every tower, person and projectile in one list of
 * entities and calls {@link #update(double)} on each of them every tick.
 * Each subclass answers in its own way: people move, towers fire and
 * projectiles fly. Positions are in tile units, so (2.5, 3.5) is the centre
 * of the tile at column 2, row 3.
 *
 * @author Jake
 * @version 2026
 */
public abstract class Entity {

    /** The horizontal position, in tile units. */
    protected double x;

    /** The vertical position, in tile units. */
    protected double y;


    /**
     * Constructs an entity at the given position.
     *
     * @param x the horizontal position, in tile units
     * @param y the vertical position, in tile units
     * @throws IllegalArgumentException if either coordinate is not a finite number
     */
    protected Entity(final double x, final double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Position must be finite, got (" + x + ", " + y + ").");
        }
        this.x = x;
        this.y = y;
    }


    /**
     * Advances this entity by the given amount of time.
     *
     * <p>Callers must not add or remove entities while looping over them.
     * Any new entities this one creates (such as projectiles fired by a
     * tower) are returned instead, so the caller can add them after its loop.
     *
     * @param deltaTime the time since the last update, in seconds; must not be negative
     * @return the new entities created during this update; empty if there are none, never null
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    public abstract List<Entity> update(double deltaTime);


    /**
     * Returns the horizontal position of this entity.
     *
     * @return the x-coordinate, in tile units
     */
    public double getX() {
        return x;
    }


    /**
     * Returns the vertical position of this entity.
     *
     * @return the y-coordinate, in tile units
     */
    public double getY() {
        return y;
    }


    /**
     * Checks that a time step is usable, for subclasses to call at the top of
     * {@link #update(double)}.
     *
     * @param deltaTime the time step to check, in seconds
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    protected static void validateDeltaTime(final double deltaTime) {
        if (!Double.isFinite(deltaTime) || deltaTime < 0) {
            throw new IllegalArgumentException("deltaTime must be a finite, non-negative number, got " + deltaTime);
        }
    }
}
