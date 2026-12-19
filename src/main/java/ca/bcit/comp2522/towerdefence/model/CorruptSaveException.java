package ca.bcit.comp2522.towerdefence.model;

/**
 * Thrown when a save can't be read or doesn't fit the game it is loaded
 * into: the text is damaged, it was written by a newer version, or it names
 * a wave set, wave or tile the game doesn't have.
 *
 * <p>It is checked, because a damaged save file is something the program
 * should expect and tell the player about, not a bug.
 *
 * @author Jake
 * @version 2026
 */
public class CorruptSaveException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs the exception with a message saying what is wrong.
     *
     * @param message what is wrong with the save
     */
    public CorruptSaveException(final String message) {
        super(message);
    }

    /**
     * Constructs the exception with a message and the problem that caused it.
     *
     * @param message what is wrong with the save
     * @param cause   the problem found while reading it
     */
    public CorruptSaveException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
