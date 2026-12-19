package ca.bcit.comp2522.towerdefence.model;

import java.util.List;
import java.util.Objects;

/**
 * Everything needed to bring back a game saved between waves (D10).
 *
 * <p>A save is taken only between waves, so there are no people,
 * projectiles or spawner timing to store: just the player's numbers and the
 * towers. The waves themselves are not stored either (D11). The save names
 * the wave set it was played with and how many of its waves were cleared,
 * and the waves are rebuilt from code when the game is restored.
 *
 * <p>Towers are stored by type, tile, level, whether they are active, and
 * their targeting mode. A manual target is not stored, since there is
 * nobody on the map between waves.
 *
 * @param waveSetId     the ID of the wave set the game was played with; not blank
 * @param wavesCleared  how many waves had been cleared; not negative
 * @param cash          the player's cash; not negative
 * @param health        the player's health; positive, since a lost game can't be saved
 * @param enemiesKilled how many intruders had been killed; not negative
 * @param alliesSaved   how many allies had been saved; not negative
 * @param moneyEarned   how much money had been earned; not negative
 * @param towers        the towers, in the order they were built; copied, never null
 * @author Jake
 * @version 2026
 */
public record SaveData(String waveSetId,
                       int wavesCleared,
                       int cash,
                       int health,
                       int enemiesKilled,
                       int alliesSaved,
                       int moneyEarned,
                       List<TowerSave> towers) {

    /**
     * Checks and copies the fields.
     *
     * @throws IllegalArgumentException if waveSetId is blank or has whitespace,
     *                                  health is not positive, or another
     *                                  number is negative
     * @throws NullPointerException     if waveSetId, towers or a tower in it is null
     */
    public SaveData {
        Objects.requireNonNull(waveSetId, "waveSetId must not be null");
        if (waveSetId.isBlank() || waveSetId.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("waveSetId must be one word, got \"" + waveSetId + "\"");
        }
        requireNotNegative(wavesCleared, "wavesCleared");
        requireNotNegative(cash, "cash");
        if (health <= 0) {
            throw new IllegalArgumentException("health must be positive, got " + health);
        }
        requireNotNegative(enemiesKilled, "enemiesKilled");
        requireNotNegative(alliesSaved, "alliesSaved");
        requireNotNegative(moneyEarned, "moneyEarned");
        Objects.requireNonNull(towers, "towers must not be null");
        towers = List.copyOf(towers);
    }


    /**
     * One saved tower.
     *
     * @param type   the kind of tower; never null
     * @param x      the column of its tile; not negative
     * @param y      the row of its tile; not negative
     * @param level  its level, from 1 to {@link Tower#MAX_LEVEL}
     * @param active whether it was allowed to act
     * @param mode   how it chose its targets; never null
     * @author Jake
     * @version 2026
     */
    public record TowerSave(TowerType type, int x, int y, int level, boolean active, TargetMode mode) {

        /**
         * Checks the fields.
         *
         * @throws IllegalArgumentException if x or y is negative or level is out of range
         * @throws NullPointerException     if type or mode is null
         */
        public TowerSave {
            Objects.requireNonNull(type, "type must not be null");
            Objects.requireNonNull(mode, "mode must not be null");
            requireNotNegative(x, "x");
            requireNotNegative(y, "y");
            if (level < 1 || level > Tower.MAX_LEVEL) {
                throw new IllegalArgumentException(
                        "level must be from 1 to " + Tower.MAX_LEVEL + ", got " + level);
            }
        }
    }


    private static void requireNotNegative(final int value, final String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative, got " + value);
        }
    }
}
