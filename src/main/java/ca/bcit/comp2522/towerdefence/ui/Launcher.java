package ca.bcit.comp2522.towerdefence.ui;

/**
 * Starts the game from a runnable jar.
 *
 * <p>Java refuses to launch a jar whose main class extends JavaFX's
 * {@code Application} unless JavaFX is on the module path, which a plain
 * {@code java -jar} doesn't set up. Starting from this ordinary class, which
 * then hands over to {@link TowerDefenceApp}, avoids that check.
 *
 * @author Fawaz
 * @version 2026
 */
public final class Launcher {

    private Launcher() {
    }


    /**
     * Launches the game.
     *
     * @param args command-line arguments, passed on to JavaFX
     */
    public static void main(final String[] args) {
        TowerDefenceApp.main(args);
    }
}