package ca.bcit.comp2522.towerdefence.model;

/**
 * How fast something moves across the map.
 *
 * <p>Each speed maps to a rate in tiles per second. The model works in tile
 * units, where one tile is 1.0 wide and tall, so the UI is free to choose
 * how many pixels a tile takes up.
 *
 * @author Fawaz
 * @author Jake
 * @version 2026
 */
public enum Speed {
    SLOW(1.0),
    NORMAL(2.0),
    FAST(2.2);

    private final double tilesPerSecond;


    Speed(final double tilesPerSecond) {
        this.tilesPerSecond = tilesPerSecond;
    }


    /**
     * Returns how many tiles something at this speed covers in one second.
     *
     * @return the rate in tiles per second, always positive
     */
    public double getTilesPerSecond() {
        return tilesPerSecond;
    }
}
