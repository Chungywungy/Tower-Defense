package ca.bcit.comp2522.towerdefence.model;

import java.util.Objects;

/**
 * Represents one square of the game map's grid.
 *
 * <p>A tile has a fixed position and a fixed buildability: towers can only
 * be placed on buildable tiles, while people walk along the tiles that make
 * up the map's path. The only thing about a tile that changes during play is
 * whether it is occupied by a tower or person. Two tiles are equal if they
 * have the same position, regardless of their occupancy.
 *
 * @author Fawaz
 * @version 2026
 */
public class Tile {

    private final int x;
    private final int y;
    private final boolean buildable;
    private boolean occupied;


    /**
     * Constructs a tile for other objects to be placed on.
     *
     * @param x         the horizontal position of this tile; must not be negative
     * @param y         the vertical position of this tile; must not be negative
     * @param buildable true if a tower can be built on the tile
     * @param occupied  true if a tower or person is on the tile
     * @throws IllegalArgumentException if either coordinate is negative
     */
    public Tile(final int x, final int y, final boolean buildable, final boolean occupied) {
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException("X: " + x + " and Y: " + y + " must both be non-negative integers.");
        }
        this.x = x;
        this.y = y;
        this.buildable = buildable;
        this.occupied = occupied;
    }


    /**
     * Returns the x-coordinate of this tile.
     *
     * @return the x-coordinate, never negative
     */
    public int getX() {
        return x;
    }


    /**
     * Returns the y-coordinate of this tile.
     *
     * @return the y-coordinate, never negative
     */
    public int getY() {
        return y;
    }


    /**
     * Returns whether a tower can be built on this tile.
     *
     * @return true if a tower can be built on this tile
     */
    public boolean isBuildable() {
        return buildable;
    }


    /**
     * Returns whether a tower or person is currently on this tile.
     *
     * @return true if this tile is occupied
     */
    public boolean isOccupied() {
        return occupied;
    }


    /**
     * Sets whether a tower or person is on this tile.
     *
     * @param occupied true if a tower or person is now on this tile
     */
    public void setOccupied(final boolean occupied) {
        this.occupied = occupied;
    }


    /**
     * Indicates whether another object is a Tile with the same coordinates.
     *
     * @param other the object to compare with; may be null
     * @return true if other is a Tile with the same coordinates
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
        final Tile that = (Tile) other;
        return this.x == that.x && this.y == that.y;
    }


    /**
     * Returns a hash code consistent with {@code equals}, based only on position.
     *
     * @return a hash code for this tile
     */
    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }


    /**
     * Returns a String describing this tile.
     *
     * @return a String in the form {@code Tile[x=1, y=2, buildable=true, occupied=false]}
     */
    @Override
    public String toString() {
        return "Tile[x=" + x + ", y=" + y + ", buildable=" + buildable + ", occupied=" + occupied + "]";
    }
}
