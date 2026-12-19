package ca.bcit.comp2522.towerdefence.model;

/**
 * Which side a person is on.
 *
 * @author Fawaz
 * @version 2026
 */
public enum PersonType {

    /** A civilian whom the player wants to let through, earning cash when it reaches the end. */
    ALLY,

    /** An attacker whom the player wants to stop, costing health when it reaches the end. */
    INTRUDER
}
