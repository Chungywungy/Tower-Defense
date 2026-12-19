package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.Tower;

/**
 * A read-only view of the player's control groups, for the screen to show.
 *
 * <p>Groups are numbered 1 to {@value ControlGroups#GROUP_COUNT}; on the
 * keyboard, group 10 is the 0 key. The screen depends on this instead of on
 * {@link ControlGroups}, so it can show the groups but not change them.
 *
 * @author Jake
 * @version 2026
 */
public interface ControlGroupsView {

    /**
     * Returns the group a tower is in.
     *
     * @param tower the tower; must not be null
     * @return the tower's group number, or {@link ControlGroups#NO_GROUP} if it is in none
     * @throws NullPointerException if tower is null
     */
    int groupOf(Tower tower);

    /**
     * Returns how many towers are in a group.
     *
     * @param group the group number, from 1 to {@value ControlGroups#GROUP_COUNT}
     * @return the number of towers in the group
     * @throws IllegalArgumentException if group is out of range
     */
    int sizeOf(int group);

    /**
     * Returns whether a group is toggled on.
     *
     * @param group the group number, from 1 to {@value ControlGroups#GROUP_COUNT}
     * @return true if the group is on
     * @throws IllegalArgumentException if group is out of range
     */
    boolean isOn(int group);

    /**
     * Returns whether "all attack towers" is toggled on.
     *
     * @return true if every attack tower is toggled, grouped or not
     */
    boolean isAllOn();

    /**
     * Returns whether a tower is toggled: right-clicks aim it and the fire key fires it.
     *
     * @param tower the tower; must not be null
     * @return true if the tower is an attack tower and "all" is on, or its group is on
     * @throws NullPointerException if tower is null
     */
    boolean isToggled(Tower tower);
}
