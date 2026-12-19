package ca.bcit.comp2522.towerdefence.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameMapTest {

    /** Path: (0,0) → (1,0) → (2,0) → (2,1) → (2,2) on a 4x3 grid. */
    private GameMap map;


    @BeforeEach
    void setUp() {
        map = GameMap.fromWaypoints(4, 3, new int[][] {{0, 0}, {2, 0}, {2, 2}});
    }


    private static Tile pathTile(final int x, final int y) {
        return new Tile(x, y, false, false);
    }


    @Test
    void fromWaypointsExpandsStraightLinesInOrder() {
        final List<Tile> expected = List.of(
                pathTile(0, 0), pathTile(1, 0), pathTile(2, 0), pathTile(2, 1), pathTile(2, 2));
        assertEquals(expected, map.getPath());
    }


    @Test
    void getNextTileWalksThePathInOrder() {
        final List<Tile> walked = new ArrayList<>();
        Tile current = map.getStartTile();
        while (current != null) {
            walked.add(current);
            current = map.getNextTile(current);
        }
        assertEquals(map.getPath(), walked);
    }


    @Test
    void getNextTileReturnsNullAtTheEnd() {
        assertNull(map.getNextTile(map.getEndTile()));
    }


    @Test
    void getNextTileAcceptsAnEqualTileAndReturnsTheMapsOwnInstance() {
        final Tile next = map.getNextTile(pathTile(1, 0));
        assertSame(map.getTile(2, 0), next);
    }


    @Test
    void getNextTileRejectsATileOffThePath() {
        assertThrows(IllegalArgumentException.class, () -> map.getNextTile(map.getTile(0, 2)));
    }


    @Test
    void getNextTileRejectsNull() {
        assertThrows(NullPointerException.class, () -> map.getNextTile(null));
    }


    @Test
    void pathTilesAreNotBuildableAndEveryOtherTileIs() {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                final Tile tile = map.getTile(x, y);
                assertEquals(x, tile.getX());
                assertEquals(y, tile.getY());
                assertEquals(!map.isOnPath(tile), tile.isBuildable(), "tile " + tile);
                assertFalse(tile.isOccupied());
            }
        }
    }


    @Test
    void startAndEndTiles() {
        assertEquals(pathTile(0, 0), map.getStartTile());
        assertEquals(pathTile(2, 2), map.getEndTile());
    }


    @Test
    void getTileRejectsOutOfBounds() {
        assertThrows(IllegalArgumentException.class, () -> map.getTile(4, 0));
        assertThrows(IllegalArgumentException.class, () -> map.getTile(0, 3));
        assertThrows(IllegalArgumentException.class, () -> map.getTile(-1, 0));
    }


    @Test
    void pathIsUnmodifiable() {
        assertThrows(UnsupportedOperationException.class, () -> map.getPath().clear());
    }


    @Test
    void tileCentres() {
        assertEquals(2.5, GameMap.centerX(pathTile(2, 1)));
        assertEquals(1.5, GameMap.centerY(pathTile(2, 1)));
    }


    @Test
    void constructorRejectsNonAdjacentTiles() {
        final List<Tile> path = List.of(pathTile(0, 0), pathTile(2, 0));
        assertThrows(IllegalArgumentException.class, () -> new GameMap(3, 1, path));
    }


    @Test
    void constructorRejectsDiagonalSteps() {
        final List<Tile> path = List.of(pathTile(0, 0), pathTile(1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GameMap(2, 2, path));
    }


    @Test
    void constructorRejectsRepeatedTiles() {
        final List<Tile> path = List.of(pathTile(0, 0), pathTile(1, 0), pathTile(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new GameMap(2, 1, path));
    }


    @Test
    void constructorRejectsBuildablePathTiles() {
        final List<Tile> path = List.of(new Tile(0, 0, true, false));
        assertThrows(IllegalArgumentException.class, () -> new GameMap(1, 1, path));
    }


    @Test
    void constructorRejectsTilesOutsideTheGrid() {
        final List<Tile> path = List.of(pathTile(0, 0), pathTile(1, 0));
        assertThrows(IllegalArgumentException.class, () -> new GameMap(1, 1, path));
    }


    @Test
    void constructorRejectsEmptyPathAndBadSize() {
        assertThrows(IllegalArgumentException.class, () -> new GameMap(1, 1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new GameMap(0, 1, List.of(pathTile(0, 0))));
        assertThrows(NullPointerException.class, () -> new GameMap(1, 1, null));
    }


    @Test
    void fromWaypointsRejectsDiagonalWaypoints() {
        assertThrows(IllegalArgumentException.class,
                () -> GameMap.fromWaypoints(3, 3, new int[][] {{0, 0}, {2, 2}}));
    }


    @Test
    void defaultMapIsValidAndRunsEdgeToEdge() {
        final GameMap defaultMap = GameMap.createDefault();
        assertEquals(0, defaultMap.getStartTile().getX());
        assertEquals(defaultMap.getWidth() - 1, defaultMap.getEndTile().getX());
        assertTrue(defaultMap.getPath().size() > 1);
    }
}
