package ca.bcit.comp2522.towerdefence.ui;

import ca.bcit.comp2522.towerdefence.controller.GameController;
import ca.bcit.comp2522.towerdefence.controller.KeyBindings;
import ca.bcit.comp2522.towerdefence.model.Game;
import ca.bcit.comp2522.towerdefence.model.GameListener;
import ca.bcit.comp2522.towerdefence.model.GameMap;
import ca.bcit.comp2522.towerdefence.model.GameState;
import ca.bcit.comp2522.towerdefence.model.LifetimeStats;
import ca.bcit.comp2522.towerdefence.model.RunState;
import ca.bcit.comp2522.towerdefence.model.SaveLoadException;
import ca.bcit.comp2522.towerdefence.model.SaveManager;
import ca.bcit.comp2522.towerdefence.model.Wave;
import ca.bcit.comp2522.towerdefence.model.WaveLoader;
import ca.bcit.comp2522.towerdefence.view.GameView;
import ca.bcit.comp2522.towerdefence.view.MonitorScreen;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The JavaFX application: the main menu, the game, the end-of-game screens,
 * and saving.
 *
 * <p>The player is an overseer in a control room, so the screens around the
 * game are security monitors: the main menu is a live camera feed of the
 * checkpoint, a defeat cracks the monitor and loses the signal, and a victory
 * turns the feed green and shows the shift report.
 *
 * <p>Saving works like this. The waves come from the wave file, read once at
 * launch. The first launch creates default save files. The run is saved at
 * the start of every wave, so closing the window mid-run loses only the wave
 * in progress, and the main menu offers to resume it. When a run ends, its
 * counts are added to the lifetime stats and the saved run is cleared. A save
 * file that is missing, empty or damaged shows an error screen, and carrying
 * on from there replaces the saves with defaults; a bad wave file can't be
 * replaced, so the player can only log off.
 *
 * <p>The window opens at the design size and can't be made smaller than it,
 * but it can be resized, maximised or put in full screen (F11), and every
 * screen grows to fit. Switching screens keeps the window's current size.
 *
 * @author Fawaz
 * @version 2026
 */
public final class TowerDefenceApp extends Application {

    private static final String TITLE = "Tower Defence";
    private static final double WINDOW_WIDTH = 900;
    private static final double WINDOW_HEIGHT = 600;
    private static final double SPACING = 14;
    private static final double BUTTON_SPACING = 12;
    private static final KeyCode FULL_SCREEN_KEY = KeyCode.F11;

    private Stage stage;
    private GameController controller;
    private MonitorScreen monitor;
    private SaveManager saves;
    private List<Wave> waves;


    /**
     * Opens the window: on the main menu normally, or on an error screen if
     * the wave file or save files can't be read.
     *
     * @param primaryStage the window JavaFX provides
     */
    @Override
    public void start(final Stage primaryStage) {
        this.stage = primaryStage;
        stage.setTitle(TITLE);
        stage.setFullScreenExitHint("Press F11 to leave full screen.");
        saves = new SaveManager(SaveManager.defaultDirectory());

        try {
            waves = WaveLoader.loadResource(WaveLoader.DEFAULT_RESOURCE);
            saves.createDefaultsIfFirstLaunch();
            showMainMenu();
        } catch (final SaveLoadException e) {
            if (waves == null) {
                showFatalError("WAVE FILE ERROR", e.getMessage());
            } else {
                showSaveError(e);
            }
        }

        stage.show();
        stage.setMinWidth(stage.getWidth());
        stage.setMinHeight(stage.getHeight());
    }


    /**
     * Stops the game loop and the monitor's timers when the window closes.
     * The run was saved at the start of its current wave.
     */
    @Override
    public void stop() {
        if (controller != null) {
            controller.stop();
        }
        stopMonitor();
    }


    // ---- screens ----

    private void showMainMenu() {
        final LifetimeStats career;
        final Optional<RunState> savedRun;
        try {
            career = saves.loadStats();
            savedRun = saves.loadRun();
        } catch (final SaveLoadException e) {
            showSaveError(e);
            return;
        }

        final Label title = text(TITLE, "monitor-title");
        final Label tagline = text("Let the allies through. Keep the intruders out.\n"
                + "You can't tell them apart until you scan them.", "monitor-subtitle");
        final Label record = text(String.format("CAREER  %d allies saved · %d intruders stopped · $%d earned",
                career.alliesSaved(), career.enemiesKilled(), career.moneyEarned()), "monitor-report");

        final List<Node> buttons = new ArrayList<>();
        savedRun.ifPresent(run -> {
            final Button resume = consoleButton("Resume shift · wave " + run.wave());
            resume.setOnAction(event -> resumeGame(run));
            buttons.add(resume);
        });
        final Button start = consoleButton(savedRun.isPresent() ? "New shift" : "Start shift");
        start.setOnAction(event -> startNewGame());
        buttons.add(start);
        final Button quit = consoleButton("Log off");
        quit.setOnAction(event -> Platform.exit());
        buttons.add(quit);

        showMonitor(new MonitorScreen("CAM 01 · MAIN GATE", MonitorScreen.Mood.NORMAL, false,
                column(title, tagline, record, buttons(buttons.toArray(new Node[0])))));
    }


    private void showDefeat(final GameState game) {
        final Label title = text("SIGNAL LOST", "monitor-title");
        final Label summary = text("The checkpoint was overrun on wave " + game.getWave() + ".",
                "monitor-subtitle");
        final Label report = text(report(game), "monitor-report");

        final Button again = consoleButton("Try again");
        again.setOnAction(event -> startNewGame());
        final Button menu = consoleButton("Main menu");
        menu.setOnAction(event -> showMainMenu());

        showMonitor(new MonitorScreen("CAM 01 · NO SIGNAL", MonitorScreen.Mood.ALERT, true,
                column(title, summary, report, buttons(again, menu))));
    }


    private void showVictory(final GameState game) {
        final Label title = text("ALL CLEAR", "monitor-title");
        final Label summary = text("Shift complete. Every wave was processed.", "monitor-subtitle");
        final Label report = text("SHIFT REPORT\n" + report(game), "monitor-report");

        final Button again = consoleButton("Next shift");
        again.setOnAction(event -> startNewGame());
        final Button menu = consoleButton("Main menu");
        menu.setOnAction(event -> showMainMenu());

        showMonitor(new MonitorScreen("CAM 01 · MAIN GATE", MonitorScreen.Mood.CLEAR, false,
                column(title, summary, report, buttons(again, menu))));
    }


    /**
     * Shows a save file problem. Carrying on replaces the saves with defaults
     * and returns to the main menu.
     */
    private void showSaveError(final SaveLoadException error) {
        final Label title = text("SAVE ERROR", "monitor-title");
        final Label message = text(error.getMessage(), "monitor-subtitle");
        message.setWrapText(true);
        final Label where = text("Saves are kept in " + saves.getDirectory() + ".\n"
                + "Starting fresh resets your career and any saved shift.", "monitor-report");
        where.setWrapText(true);

        final Button fresh = consoleButton("Start fresh");
        fresh.setOnAction(event -> {
            try {
                saves.resetToDefaults();
                showMainMenu();
            } catch (final SaveLoadException e) {
                showFatalError("SAVE ERROR", e.getMessage());
            }
        });
        final Button quit = consoleButton("Log off");
        quit.setOnAction(event -> Platform.exit());

        showMonitor(new MonitorScreen("CAM 01 · SYSTEM FAULT", MonitorScreen.Mood.ALERT, false,
                column(title, message, where, buttons(fresh, quit))));
    }


    /**
     * Shows a problem the game can't recover from, such as a damaged wave file.
     * The only way on is to log off.
     */
    private void showFatalError(final String heading, final String message) {
        final Label title = text(heading, "monitor-title");
        final Label detail = text(message, "monitor-subtitle");
        detail.setWrapText(true);
        final Button quit = consoleButton("Log off");
        quit.setOnAction(event -> Platform.exit());

        showMonitor(new MonitorScreen("CAM 01 · SYSTEM FAULT", MonitorScreen.Mood.ALERT, false,
                column(title, detail, buttons(quit))));
    }


    // ---- running a game ----

    private void startNewGame() {
        try {
            saves.clearRun();
        } catch (final SaveLoadException e) {
            showSaveError(e);
            return;
        }
        play(new Game(GameMap.createDefault(), waves));
    }


    private void resumeGame(final RunState run) {
        final Game game;
        try {
            game = Game.resume(GameMap.createDefault(), waves, run);
        } catch (final IllegalArgumentException e) {
            showSaveError(new SaveLoadException("Your saved shift doesn't fit the map: " + e.getMessage() + ".", e));
            return;
        }
        play(game);
    }


    private void play(final Game game) {
        stopMonitor();
        final GameView view = new GameView(game);
        game.addListener(autosaver(game, view));
        controller = GameController.connect(game, view,
                finished -> Platform.runLater(() -> endRun(finished)));
        final Scene scene = setScene(view.getRoot());
        KeyBindings.forController(controller).attachTo(scene);
        controller.start();
    }


    /**
     * Returns a listener that saves the run at the start of every wave, and
     * says so in the status bar if the save fails.
     */
    private GameListener autosaver(final Game game, final GameView view) {
        return new GameListener() {
            @Override
            public void onCashChanged(final int cash) {
                // only waves matter for saving
            }

            @Override
            public void onHealthChanged(final int health) {
                // only waves matter for saving
            }

            @Override
            public void onGameOver() {
                // endRun handles the end of the game
            }

            @Override
            public void onWaveStarted(final int wave) {
                try {
                    saves.saveRun(RunState.of(game));
                } catch (final SaveLoadException e) {
                    view.showStatus(e.getMessage());
                }
            }
        };
    }


    /**
     * Adds a finished run to the lifetime stats, clears the saved run, and
     * shows the defeat or victory screen.
     */
    private void endRun(final GameState game) {
        controller = null;
        try {
            saves.saveStats(saves.loadStats().plus(game));
            saves.clearRun();
        } catch (final SaveLoadException e) {
            showSaveError(e);
            return;
        }
        if (game.isVictory()) {
            showVictory(game);
        } else {
            showDefeat(game);
        }
    }


    // ---- helpers ----

    /**
     * Returns the end-of-game stats, one per line, with the values lined up.
     */
    private static String report(final GameState game) {
        return String.format("%-18s %5d%n%-18s %5d%n%-18s %5s",
                "Allies saved", game.getAlliesSaved(),
                "Intruders stopped", game.getEnemiesKilled(),
                "Money earned", "$" + game.getMoneyEarned());
    }


    private void showMonitor(final MonitorScreen screen) {
        stopMonitor();
        monitor = screen;
        setScene(screen.getRoot());
    }


    /**
     * Shows a screen in the window, keeping the window's current size: the
     * design size the first time, after that whatever the player has made it.
     * F11 toggles full screen on every screen.
     */
    private Scene setScene(final Parent root) {
        final Scene current = stage.getScene();
        final double width = current == null ? WINDOW_WIDTH : current.getWidth();
        final double height = current == null ? WINDOW_HEIGHT : current.getHeight();
        final Scene scene = new Scene(root, width, height);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == FULL_SCREEN_KEY) {
                stage.setFullScreen(!stage.isFullScreen());
                event.consume();
            }
        });
        stage.setScene(scene);
        return scene;
    }


    private void stopMonitor() {
        if (monitor != null) {
            monitor.stop();
            monitor = null;
        }
    }


    private static VBox column(final Node... children) {
        final VBox content = new VBox(SPACING, children);
        content.setAlignment(Pos.CENTER);
        content.getStyleClass().add("monitor-content");
        return content;
    }


    private static Label text(final String value, final String styleClass) {
        final Label label = new Label(value);
        label.getStyleClass().add(styleClass);
        return label;
    }


    private static Button consoleButton(final String text) {
        final Button button = new Button(text);
        button.getStyleClass().add("console-button");
        return button;
    }


    private static HBox buttons(final Node... buttons) {
        final HBox row = new HBox(BUTTON_SPACING, buttons);
        row.setAlignment(Pos.CENTER);
        row.getStyleClass().add("monitor-buttons");
        return row;
    }


    /**
     * Launches the application.
     *
     * @param args command-line arguments, passed on to JavaFX
     */
    public static void main(final String[] args) {
        launch(args);
    }
}