package ca.bcit.comp2522.towerdefence.model;

/**
 * How a tower chooses what to fire at.
 *
 * @author Fawaz
 * @version 2026
 */
public enum TargetMode {

    /** The tower fires only at the person the player selects. */
    MANUAL,

    /** The tower fires automatically at revealed allies only. */
    AUTO_ALLIES,

    /** The tower fires automatically at revealed intruders only. */
    AUTO_INTRUDERS,

    /** The tower fires automatically at any person, revealed or not. */
    AUTO_BOTH
}
