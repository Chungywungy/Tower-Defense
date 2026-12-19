package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Tile.
 *
 * @author Fawaz
 * @version 2026
 */
class TileTest {

    @Test
    void constructorRejectsNegativeX() {
        assertThrows(IllegalArgumentException.class, () -> new Tile(-1, 0, true, false));
    }

    @Test
    void constructorRejectsNegativeY() {
        assertThrows(IllegalArgumentException.class, () -> new Tile(0, -1, true, false));
    }

    @Test
    void constructorAcceptsZeroCoordinates() {
        final Tile tile = new Tile(0, 0, true, false);
        assertEquals(0, tile.getX());
        assertEquals(0, tile.getY());
    }

    @Test
    void setOccupiedChangesOccupancy() {
        final Tile tile = new Tile(2, 3, true, false);
        tile.setOccupied(true);
        assertTrue(tile.isOccupied());
        tile.setOccupied(false);
        assertFalse(tile.isOccupied());
    }

    @Test
    void equalsIgnoresOccupancy() {
        final Tile a = new Tile(1, 2, true, false);
        final Tile b = new Tile(1, 2, true, true);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void tilesAtDifferentPositionsAreNotEqual() {
        assertNotEquals(new Tile(1, 2, true, false), new Tile(2, 1, true, false));
    }

    @Test
    void toStringShowsAllFields() {
        assertEquals("Tile[x=1, y=2, buildable=true, occupied=false]",
                new Tile(1, 2, true, false).toString());
    }
}