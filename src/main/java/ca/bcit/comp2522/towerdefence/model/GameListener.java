package ca.bcit.comp2522.towerdefence.model;

/**
 * Receives notifications from {@code Game} when something the player can see changes.
 *
 * <p>The model declares this interface and the UI implements it, so the model
 * can tell the UI about changes without importing anything from JavaFX.
 * {@code Game} calls these methods; implementations should update what is
 * shown on screen and not change the game.
 *
 * <p>Shots and explosions are reported so the view can draw tracers and
 * flashes; those effects never enter the model. They, and the start of a
 * wave, do nothing by default, so a listener only implements the ones it
 * cares about.
 *
 * @author Jake
 * @author Fawaz
 * @version 2026
 */
public interface GameListener {


    /**
     * Called when the player's cash changes.
     *
     * @param cash the player's new total cash
     */
    void onCashChanged(int cash);


    /**
     * Called when the player's health changes.
     *
     * @param health the player's new health
     */
    void onHealthChanged(int health);


    /**
     * Called once when the game ends, whether the player won or lost.
     */
    void onGameOver();


    /**
     * Called when a new wave starts, before any of its people appear. This is
     * when a run is saved, since nobody is on the map.
     *
     * <p>Does nothing unless overridden, so listeners that don't care about
     * waves needn't implement it.
     *
     * @param wave the number of the wave that started, from 1
     */
    default void onWaveStarted(final int wave) {
    }


    /**
     * Called when a precision tower fires a hitscan shot. Does nothing by default.
     *
     * @param shot where the shot went and whether it hit; never null
     */
    default void onShot(final Shot shot) {
        // nothing to draw unless a listener overrides this
    }


    /**
     * Called when a shell explodes. Does nothing by default.
     *
     * @param explosion where the shell exploded and how far it reached; never null
     */
    default void onExplosion(final Explosion explosion) {
        // nothing to draw unless a listener overrides this
    }
}
