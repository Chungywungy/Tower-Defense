package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.Tower;
import ca.bcit.comp2522.towerdefence.model.TowerType;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * * The player's control groups of attack towers.
 *
 * <p>Each attack tower can be in at most one group, numbered 1 to
 * {@value #GROUP_COUNT}. Any number of groups can be toggled on at once, and
 * "all" can be toggled on to include every attack tower, grouped or not.
 * Being toggled on is the selection: right-clicks aim the toggled towers and
 * the fire key fires them. Scan towers are passive and never join a group.
 *
 * <p>Groups are input state, so they live in the controller, not the model.
 *
 * @author Jake
 * @version 2026
 */
public final class ControlGroups implements ControlGroupsView {

    /** How many control groups there are. */
    public static final int GROUP_COUNT = 10;

    /** What {@link #groupOf(Tower)} returns for a tower in no group. */
    public static final int NO_GROUP = 0;

    private final Map<Tower, Integer> groups = new IdentityHashMap<>();
    private final boolean[] on = new boolean[GROUP_COUNT + 1];
    private boolean allOn;


    /**
     * Puts an attack tower in a group, taking it out of any group it was in.
     *
     * @param tower the tower; must not be null and must be an attack tower
     * @param group the group number, from 1 to {@value #GROUP_COUNT}
     * @throws IllegalArgumentException if the tower is a scan tower or group is out of range
     * @throws NullPointerException     if tower is null
     */
    public void assign(final Tower tower, final int group) {
        Objects.requireNonNull(tower, "tower must not be null");
        requireGroup(group);
        if (tower.getType() != TowerType.ATTACKER) {
            throw new IllegalArgumentException("Only attack towers can join a control group.");
        }
        groups.put(tower, group);
    }


    /**
     * Takes a tower out of its group. Does nothing if it is in none.
     *
     * @param tower the tower; must not be null
     * @throws NullPointerException if tower is null
     */
    public void unassign(final Tower tower) {
        groups.remove(Objects.requireNonNull(tower, "tower must not be null"));
    }


    /**
     * Toggles a group on or off.
     *
     * @param group the group number, from 1 to {@value #GROUP_COUNT}
     * @throws IllegalArgumentException if group is out of range
     */
    public void toggle(final int group) {
        requireGroup(group);
        on[group] = !on[group];
    }


    /**
     * Toggles "all attack towers" on or off. This doesn't change which groups are on.
     */
    public void toggleAll() {
        allOn = !allOn;
    }


    /**
     * Returns the towers that are toggled, out of the given towers.
     *
     * @param towers the towers to choose from, such as every tower in the game; must not be null
     * @return the toggled ones, in the order given, never null
     * @throws NullPointerException if towers is null
     */
    public List<Tower> toggledAmong(final List<Tower> towers) {
        Objects.requireNonNull(towers, "towers must not be null");
        final List<Tower> toggled = new ArrayList<>();
        for (final Tower tower : towers) {
            if (isToggled(tower)) {
                toggled.add(tower);
            }
        }
        return toggled;
    }


    /**
     * Returns whether any group, or "all", is toggled on.
     *
     * @return true if anything is toggled on
     */
    public boolean isAnythingOn() {
        if (allOn) {
            return true;
        }
        for (int group = 1; group <= GROUP_COUNT; group++) {
            if (on[group]) {
                return true;
            }
        }
        return false;
    }


    @Override
    public int groupOf(final Tower tower) {
        return groups.getOrDefault(Objects.requireNonNull(tower, "tower must not be null"), NO_GROUP);
    }


    @Override
    public int sizeOf(final int group) {
        requireGroup(group);
        int size = 0;
        for (final int member : groups.values()) {
            if (member == group) {
                size++;
            }
        }
        return size;
    }


    @Override
    public boolean isOn(final int group) {
        requireGroup(group);
        return on[group];
    }


    @Override
    public boolean isAllOn() {
        return allOn;
    }


    @Override
    public boolean isToggled(final Tower tower) {
        Objects.requireNonNull(tower, "tower must not be null");
        if (tower.getType() != TowerType.ATTACKER) {
            return false;
        }
        final int group = groupOf(tower);
        return allOn || group != NO_GROUP && on[group];
    }


    /**
     * Returns the key a group is on: its number, except group
     * {@value #GROUP_COUNT}, which is the 0 key.
     *
     * @param group the group number, from 1 to {@value #GROUP_COUNT}
     * @return the key's label, such as "3" or "0"
     * @throws IllegalArgumentException if group is out of range
     */
    public static String keyName(final int group) {
        requireGroup(group);
        return String.valueOf(group % GROUP_COUNT);
    }


    /**
     * Checks that a group number is in range.
     *
     * @param group the group number
     * @throws IllegalArgumentException if group is not from 1 to {@value #GROUP_COUNT}
     */
    static void requireGroup(final int group) {
        if (group < 1 || group > GROUP_COUNT) {
            throw new IllegalArgumentException("group must be from 1 to " + GROUP_COUNT + ", got " + group);
        }
    }
}
