package ca.bcit.comp2522.towerdefence.model;

import java.util.Objects;

/**
 * The player's totals across every run they have finished.
 *
 * <p>These are stored in the lifetime stats file. When a run ends, its own
 * counts are added on with {@link #plus(GameState)}, so each run is counted
 * exactly once.
 *
 * @param enemiesKilled the number of intruders stopped; never negative
 * @param alliesSaved   the number of allies let through; never negative
 * @param moneyEarned   the money earned; never negative
 * @author Fawaz
 * @version 2026
 */
public record LifetimeStats(int enemiesKilled, int alliesSaved, int moneyEarned) {

    /** The totals before any run has been played. */
    public static final LifetimeStats NONE = new LifetimeStats(0, 0, 0);


    /**
     * Constructs a set of totals.
     *
     * @throws IllegalArgumentException if any total is negative
     */
    public LifetimeStats {
        if (enemiesKilled < 0 || alliesSaved < 0 || moneyEarned < 0) {
            throw new IllegalArgumentException("Lifetime stats must not be negative.");
        }
    }


    /**
     * Returns these totals with a finished run's counts added on.
     *
     * @param run the finished run; must not be null
     * @return the new totals; this object is unchanged
     * @throws NullPointerException if run is null
     */
    public LifetimeStats plus(final GameState run) {
        Objects.requireNonNull(run, "run must not be null");
        return new LifetimeStats(
                enemiesKilled + run.getEnemiesKilled(),
                alliesSaved + run.getAlliesSaved(),
                moneyEarned + run.getMoneyEarned());
    }
}