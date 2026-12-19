package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The grid of tiles the game is played on, and the path people walk along.
 *
 * <p>Every cell of the grid is a {@link Tile}. The tiles on the path are not
 * buildable; every other tile is. People start at the first path tile and
 * walk to the last one in order, so no pathfinding is needed.
 *
 * @author Jake
 * @version 2026
 */
public final class GameMap {

    /** Added to a tile's coordinate to get the coordinate of its centre. */
    public static final double TILE_CENTER_OFFSET = 0.5;

    private static final int DEFAULT_WIDTH = 12;
    private static final int DEFAULT_HEIGHT = 8;

    /** The number of values in a waypoint: x and y. */
    private static final int COORDINATES_PER_WAYPOINT = 2;

    /** How many steps apart, counting only up/down/left/right, two adjacent tiles are. */
    private static final int ADJACENT_DISTANCE = 1;

    /** Corners of the default path, as {x, y} pairs, walked from first to last. */
    private static final int[][] DEFAULT_WAYPOINTS = {
            {0, 1},
            {4, 1},
            {4, 5},
            {8, 5},
            {8, 2},
            {11, 2},
    };

    private final int width;
    private final int height;
    private final Tile[][] grid;
    private final List<Tile> entityPath;
    private final Map<Tile, Integer> pathIndex;


    /**
     * Constructs a map of the given size with the given path.
     *
     * <p>The path tiles become part of the grid as they are. Every other cell
     * is filled with a new buildable, unoccupied tile.
     *
     * @param width  the number of columns; must be positive
     * @param height the number of rows; must be positive
     * @param path   the path tiles in walking order; must not be empty, every
     *               tile must be inside the grid and not buildable, each
     *               tile must be next to the one before it (not diagonally),
     *               and no tile may appear twice
     * @throws IllegalArgumentException if any of the rules above is broken
     * @throws NullPointerException     if path or any tile in it is null
     */
    public GameMap(final int width, final int height, final List<Tile> path) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Map size must be positive, got " + width + "x" + height + ".");
        }
        Objects.requireNonNull(path, "path must not be null");
        if (path.isEmpty()) {
            throw new IllegalArgumentException("path must contain at least one tile.");
        }

        this.width = width;
        this.height = height;
        this.grid = new Tile[height][width];
        this.pathIndex = new HashMap<>();

        Tile previous = null;
        for (int i = 0; i < path.size(); i++) {
            final Tile tile = Objects.requireNonNull(path.get(i), "path tile " + i + " must not be null");
            validatePathTile(tile, previous, i);
            grid[tile.getY()][tile.getX()] = tile;
            pathIndex.put(tile, i);
            previous = tile;
        }
        this.entityPath = Collections.unmodifiableList(new ArrayList<>(path));

        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                if (grid[row][col] == null) {
                    grid[row][col] = new Tile(col, row, true, false);
                }
            }
        }
    }


    /**
     * Builds a map whose path runs in straight lines between the given corners.
     *
     * <p>For example, the waypoints {@code {0,0}, {2,0}, {2,1}} make the path
     * (0,0) → (1,0) → (2,0) → (2,1).
     *
     * @param width     the number of columns; must be positive
     * @param height    the number of rows; must be positive
     * @param waypoints the corners of the path as {x, y} pairs, in walking
     *                  order; must not be empty, and each pair must share a
     *                  row or a column with the pair before it
     * @return the new map
     * @throws IllegalArgumentException if a waypoint is not an {x, y} pair, two
     *                                  waypoints in a row are not in a straight
     *                                  line, or the resulting path is invalid
     * @throws NullPointerException     if waypoints or any pair in it is null
     */
    public static GameMap fromWaypoints(final int width, final int height, final int[]... waypoints) {
        Objects.requireNonNull(waypoints, "waypoints must not be null");
        if (waypoints.length == 0) {
            throw new IllegalArgumentException("waypoints must contain at least one point.");
        }

        final List<Tile> path = new ArrayList<>();
        int[] previous = null;
        for (final int[] point : waypoints) {
            Objects.requireNonNull(point, "waypoint must not be null");
            if (point.length != COORDINATES_PER_WAYPOINT) {
                throw new IllegalArgumentException("Each waypoint must be an {x, y} pair.");
            }
            if (previous == null) {
                path.add(new Tile(point[0], point[1], false, false));
            } else {
                addStraightLine(path, previous[0], previous[1], point[0], point[1]);
            }
            previous = point;
        }
        return new GameMap(width, height, path);
    }


    /**
     * Builds the hard-coded map used until more maps are added.
     *
     * @return a new copy of the default map
     */
    public static GameMap createDefault() {
        return fromWaypoints(DEFAULT_WIDTH, DEFAULT_HEIGHT, DEFAULT_WAYPOINTS);
    }


    /**
     * Returns the x-coordinate of the centre of a tile, in tile units.
     *
     * @param tile the tile; must not be null
     * @return the x-coordinate of the tile's centre
     */
    public static double centerX(final Tile tile) {
        return tile.getX() + TILE_CENTER_OFFSET;
    }


    /**
     * Returns the y-coordinate of the centre of a tile, in tile units.
     *
     * @param tile the tile; must not be null
     * @return the y-coordinate of the tile's centre
     */
    public static double centerY(final Tile tile) {
        return tile.getY() + TILE_CENTER_OFFSET;
    }


    /**
     * Returns the path tile that comes after the given one.
     *
     * @param current a tile on the path; any tile with the same coordinates
     *                as a path tile counts
     * @return the next tile on the path, or null if current is the last one
     * @throws IllegalArgumentException if current is not on the path
     * @throws NullPointerException     if current is null
     */
    public Tile getNextTile(final Tile current) {
        Objects.requireNonNull(current, "current must not be null");
        final Integer index = pathIndex.get(current);
        if (index == null) {
            throw new IllegalArgumentException(current + " is not on the path.");
        }
        final int nextIndex = index + 1;
        if (nextIndex >= entityPath.size()) {
            return null;
        }
        return entityPath.get(nextIndex);
    }


    /**
     * Returns the tile at the given grid position.
     *
     * @param x the column
     * @param y the row
     * @return the tile at that position, never null
     * @throws IllegalArgumentException if the position is outside the grid
     */
    public Tile getTile(final int x, final int y) {
        if (!isInBounds(x, y)) {
            throw new IllegalArgumentException("(" + x + ", " + y + ") is outside the "
                    + width + "x" + height + " map.");
        }
        return grid[y][x];
    }


    /**
     * Returns whether a grid position is inside this map.
     *
     * @param x the column
     * @param y the row
     * @return true if the position is inside the grid
     */
    public boolean isInBounds(final int x, final int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }


    /**
     * Returns whether a tile is on the path.
     *
     * @param tile the tile to check; any tile with the same coordinates as a path tile counts
     * @return true if the tile is on the path
     * @throws NullPointerException if tile is null
     */
    public boolean isOnPath(final Tile tile) {
        Objects.requireNonNull(tile, "tile must not be null");
        return pathIndex.containsKey(tile);
    }


    /**
     * Returns the path in walking order.
     *
     * @return an unmodifiable list of the path tiles
     */
    public List<Tile> getPath() {
        return entityPath;
    }


    /**
     * Returns the tile people spawn on.
     *
     * @return the first path tile
     */
    public Tile getStartTile() {
        return entityPath.get(0);
    }


    /**
     * Returns the tile people walk to.
     *
     * @return the last path tile
     */
    public Tile getEndTile() {
        return entityPath.get(entityPath.size() - 1);
    }


    /**
     * Returns the number of columns in this map.
     *
     * @return the width, always positive
     */
    public int getWidth() {
        return width;
    }


    /**
     * Returns the number of rows in this map.
     *
     * @return the height, always positive
     */
    public int getHeight() {
        return height;
    }


    private void validatePathTile(final Tile tile, final Tile previous, final int index) {
        if (!isInBounds(tile.getX(), tile.getY())) {
            throw new IllegalArgumentException(describe(index, tile) + " is outside the map.");
        }
        if (tile.isBuildable()) {
            throw new IllegalArgumentException(describe(index, tile) + " must not be buildable.");
        }
        if (pathIndex.containsKey(tile)) {
            throw new IllegalArgumentException(describe(index, tile) + " appears more than once.");
        }
        if (previous != null) {
            final int distance = Math.abs(tile.getX() - previous.getX()) + Math.abs(tile.getY() - previous.getY());
            if (distance != ADJACENT_DISTANCE) {
                throw new IllegalArgumentException(describe(index, tile)
                        + " is not next to the tile before it, " + previous + ".");
            }
        }
    }


    private static String describe(final int index, final Tile tile) {
        return "Path tile " + index + " " + tile;
    }


    private static void addStraightLine(final List<Tile> path, final int fromX, final int fromY,
                                        final int toX, final int toY) {
        final int dx = Integer.signum(toX - fromX);
        final int dy = Integer.signum(toY - fromY);
        if (dx != 0 && dy != 0) {
            throw new IllegalArgumentException("Waypoints (" + fromX + ", " + fromY + ") and ("
                    + toX + ", " + toY + ") are not in a straight line.");
        }
        int x = fromX;
        int y = fromY;
        while (x != toX || y != toY) {
            x += dx;
            y += dy;
            path.add(new Tile(x, y, false, false));
        }
    }
}
