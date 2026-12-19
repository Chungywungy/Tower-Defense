package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.Tower;

/**
 * What {@link GameController} needs from the screen: ways to show the
 * results of the player's input.
 *
 * <p>The game screen implements this. Keeping it an interface means the
 * controller never touches JavaFX widgets, so its rules can be unit-tested
 * with a simple fake instead of a running JavaFX toolkit.
 *
 * @author Jake
 * @version 2026
 */
public interface GameDisplay {

    /**
     * Shows a short message to the player.
     *
     * @param message the message to show; never null
     */
    void showStatus(String message);

    /**
     * Shows the details of the selected tower, or hides them.
     *
     * @param tower the tower to show, or null to show none
     */
    void showSelectedTower(Tower tower);

    /**
     * Clears the player's choice of tower type to build.
     */
    void clearBuildChoice();

    /**
     * Shows whether the game is paused.
     *
     * @param paused true if the game is paused
     */
    void showPaused(boolean paused);

    /**
     * Shows the player's control groups: which towers are in which group,
     * and which groups are toggled on. The screen may keep the view and read
     * it again on each redraw, because it always shows the current groups.
     *
     * @param groups the control groups, read-only; never null
     */
    void showGroups(ControlGroupsView groups);

    /**
     * Redraws everything that changes from frame to frame.
     */
    void refresh();
}
