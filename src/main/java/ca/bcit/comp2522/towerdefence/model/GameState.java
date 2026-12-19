package ca.bcit.comp2522.towerdefence.model;

import java.util.List;

/**
 * A read-only view of a {@link Game}, for the parts of the program that only
 * show the game.
 *
 * <p>The views depend on this instead of on {@code Game}, so the compiler
 * stops them from changing the game: only the controller holds the
 * {@code Game} itself. Registering a listener is allowed, because it lets a
 * view hear about changes without changing anything.
 *
 * <p>This only covers the game's own methods. The map, tiles and entities it
 * returns are the real objects, so a view must still treat them as read-only.
 *
 * @author Jake
 * @version 2026
 */
public interface GameState {

    /**
     * Returns the current cash the player holds.
     *
     * @return the current cash the player holds, never negative
     */
    int getCash();

    /**
     * Returns the current health of the player.
     *
     * @return the current health of the player, never negative
     */
    int getHealth();

    /**
     * Returns the number of allies a player has saved.
     *
     * @return the number of allies a player has saved, never negative
     */
    int getAlliesSaved();

    /**
     * Returns the amount of money earned since this game began.
     *
     * @return the total money earned, never negative
     */
    int getMoneyEarned();

    /**
     * Returns the number of intruders killed.
     *
     * @return the number of intruders killed, never negative
     */
    int getEnemiesKilled();

    /**
     * Returns whether the game has ended.
     *
     * @return true if the game has ended, whether the player won or lost
     */
    boolean isGameOver();

    /**
     * Returns whether the game has been won.
     *
     * @return true if the game ended because every wave was cleared
     */
    boolean isVictory();

    /**
     * Returns the number of the wave being played.
     *
     * @return the number of the wave being played, or 0 if no wave has started yet
     */
    int getWave();

    /**
     * Returns how many waves the game has in total.
     *
     * @return the total number of waves, always positive
     */
    int getWaveCount();

    /**
     * Returns whether the game is waiting for the player to start the next wave.
     *
     * @return true before the first wave and after each wave is cleared,
     *         until the next wave starts; false while a wave is being played
     *         and once the game is over
     */
    boolean isBetweenWaves();

    /**
     * Returns the grid of tiles the game is played on.
     *
     * @return the grid of tiles the game is played on
     */
    GameMap getMap();

    /**
     * Returns an unmodifiable view of the entities.
     *
     * @return an unmodifiable view of the entities; it reflects entities added later
     */
    List<Entity> getEntities();

    /**
     * Returns what a new tower of the given type costs to build.
     *
     * @param type the kind of tower; must not be null
     * @return the tower's price, never negative
     * @throws NullPointerException if type is null
     */
    int getTowerPrice(TowerType type);

    /**
     * Registers a listener to be told when the player's cash or health changes
     * or the game ends.
     *
     * @param listener the listener to register; must not be null
     * @throws NullPointerException if listener is null
     */
    void addListener(GameListener listener);
}