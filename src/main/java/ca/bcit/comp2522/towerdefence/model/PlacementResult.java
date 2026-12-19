package ca.bcit.comp2522.towerdefence.model;

/**
 * Whether a tower can be built on a tile, and if not, why not.
 *
 * <p>{@link Game#canPlace(TowerType, Tile)} returns one of these so the UI
 * can tell the player what went wrong without repeating the game's rules.
 *
 * @author Jake
 * @version 2026
 */
public enum PlacementResult {

    /** The tower can be built. */
    OK,

    /** The tile is part of the path, or is otherwise not buildable. */
    NOT_BUILDABLE,

    /** The tile already holds a tower. */
    OCCUPIED,

    /** The player does not have enough cash for the tower. */
    CANT_AFFORD,

    /** Nothing can be built because the game has ended. */
    GAME_OVER
}
