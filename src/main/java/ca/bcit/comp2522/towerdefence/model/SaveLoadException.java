package ca.bcit.comp2522.towerdefence.model;

/**
 * Thrown when a save file or the wave file can't be read or written.
 *
 * <p>The message is written for the player: it says which file went wrong
 * and how, such as "Your save file run.json is damaged: health must be at
 * least 1, got -4." The UI shows it as it is.
 *
 * @author Fawaz
 * @version 2026
 */
public final class SaveLoadException extends Exception {

    private static final long serialVersionUID = 1L;


    /**
     * Constructs an exception with a message for the player.
     *
     * @param message what went wrong, written for the player
     */
    public SaveLoadException(final String message) {
        super(message);
    }


    /**
     * Constructs an exception with a message for the player and the error that caused it.
     *
     * @param message what went wrong, written for the player
     * @param cause   the underlying error
     */
    public SaveLoadException(final String message, final Throwable cause) {
        super(message, cause);
    }
}