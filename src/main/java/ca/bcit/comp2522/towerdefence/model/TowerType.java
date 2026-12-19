package ca.bcit.comp2522.towerdefence.model;

/**
 * The kinds of tower the player can build.
 *
 * @author Fawaz
 * @version 2026
 */
public enum TowerType {

    /** A tower that damages the people it fires at. */
    ATTACKER,

    /** A tower that reveals whether people in range are allies or intruders. */
    SCANNER
}
