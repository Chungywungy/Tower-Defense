package ca.bcit.comp2522.towerdefence.model;

import java.util.List;
import java.util.Objects;

/**
 * Everything needed to resume a run: the wave to restart, the player's cash,
 * health and counts so far, and the towers on the map.
 *
 * <p>A run is saved at the start of each wave, when nobody is on the map, so
 * people and projectiles never need saving. Resuming restarts that wave from
 * its beginning with {@link Game#resume(GameMap, List, RunState)}.
 *
 * @param wave          the wave to restart, from 1
 * @param cash          the player's cash; never negative
 * @param health        the player's health; at least 1, since a run with no
 *                      health has already ended
 * @param enemiesKilled the intruders stopped so far this run; never negative
 * @param alliesSaved   the allies let through so far this run; never negative
 * @param moneyEarned   the money earned so far this run; never negative
 * @param towers        the towers on the map; never null
 * @author Fawaz
 * @version 2026
 */
public record RunState(int wave, int cash, int health, int enemiesKilled, int alliesSaved, int moneyEarned,
                       List<TowerState> towers) {

    /**
     * Constructs a saved run, keeping its own copy of the tower list.
     *
     * @throws IllegalArgumentException if wave or health is below 1, or a count is negative
     * @throws NullPointerException     if towers is null or contains null
     */
    public RunState {
        if (wave < 1) {
            throw new IllegalArgumentException("wave must be at least 1, got " + wave);
        }
        if (health < 1) {
            throw new IllegalArgumentException("health must be at least 1, got " + health);
        }
        if (cash < 0 || enemiesKilled < 0 || alliesSaved < 0 || moneyEarned < 0) {
            throw new IllegalArgumentException("cash and counts must not be negative");
        }
        towers = List.copyOf(Objects.requireNonNull(towers, "towers must not be null"));
    }


    /**
     * Takes a snapshot of a game in progress.
     *
     * @param game the game; must not be null, over, or before its first wave
     * @return the snapshot
     * @throws IllegalArgumentException if the game is over or hasn't started a wave
     * @throws NullPointerException     if game is null
     */
    public static RunState of(final GameState game) {
        Objects.requireNonNull(game, "game must not be null");
        if (game.isGameOver()) {
            throw new IllegalArgumentException("A finished game can't be saved.");
        }
        final List<TowerState> towers = game.getEntities().stream()
                .filter(Tower.class::isInstance)
                .map(Tower.class::cast)
                .map(TowerState::of)
                .toList();
        return new RunState(game.getWave(), game.getCash(), game.getHealth(), game.getEnemiesKilled(),
                game.getAlliesSaved(), game.getMoneyEarned(), towers);
    }


    /**
     * One tower on the map: what it is, where it stands and how it is set up.
     * Aim points aren't saved, so a resumed tower starts unaimed.
     *
     * @param type   the kind of tower; never null
     * @param x      the column of its tile; never negative
     * @param y      the row of its tile; never negative
     * @param level  its level, from 1 to {@link Tower#MAX_LEVEL}
     * @param active whether it is allowed to act
     */
    public record TowerState(TowerType type, int x, int y, int level, boolean active) {

        /**
         * Constructs a tower's saved state.
         *
         * @throws IllegalArgumentException if x or y is negative or level is out of range
         * @throws NullPointerException     if type is null
         */
        public TowerState {
            Objects.requireNonNull(type, "type must not be null");
            if (x < 0 || y < 0) {
                throw new IllegalArgumentException("tile must not be negative, got [" + x + ", " + y + "]");
            }
            if (level < 1 || level > Tower.MAX_LEVEL) {
                throw new IllegalArgumentException("level must be from 1 to " + Tower.MAX_LEVEL + ", got " + level);
            }
        }


        /**
         * Takes a snapshot of a tower.
         *
         * @param tower the tower; must not be null
         * @return the snapshot
         */
        public static TowerState of(final Tower tower) {
            return new TowerState(tower.getType(), (int) Math.floor(tower.getX()), (int) Math.floor(tower.getY()),
                    tower.getLevel(), tower.isActive());
        }
    }
}