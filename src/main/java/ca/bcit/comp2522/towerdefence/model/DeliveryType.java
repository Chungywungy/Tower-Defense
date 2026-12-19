package ca.bcit.comp2522.towerdefence.model;

/**
 * How a tower's attack reaches its targets.
 *
 * @author Fawaz
 * @version 2026
 */
public enum DeliveryType {

    /** The attack hits every person within a radius of where it lands. */
    AREA,

    /** The attack hits only its chosen target. */
    PRECISION
}
