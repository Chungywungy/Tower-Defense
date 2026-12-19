package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.Entity;
import ca.bcit.comp2522.towerdefence.model.Game;
import ca.bcit.comp2522.towerdefence.model.GameListener;
import ca.bcit.comp2522.towerdefence.model.PlacementResult;
import ca.bcit.comp2522.towerdefence.model.Tile;
import ca.bcit.comp2522.towerdefence.model.Tower;
import ca.bcit.comp2522.towerdefence.model.TowerType;
import ca.bcit.comp2522.towerdefence.view.GameView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Turns the player's input into calls on {@link Game}, and runs the game loop.
 *
 * <p>The controller owns the game loop, pausing, and what the player has
 * selected: the tower being looked at and the type of tower chosen to build.
 * It decides what each click means and tells the screen what to show through
 * {@link GameDisplay}. All game rules stay in the model.
 *
 * <p>Attack towers are aimed by hand: a right-click aims the selected attack
 * tower at that spot, and holding the fire key ({@link #startFiring()} and
 * {@link #stopFiring()}) holds its trigger.
 *
 * <p>Attack towers can also be put in control groups. While any group, or
 * "all", is toggled on, right-clicks aim every toggled tower at the same spot
 * and the fire key fires them all; each tower keeps its own aim point, so
 * groups can be aimed one after another. With nothing toggled, the selected
 * tower is used as before.
 *
 * <p>Input arrives through plain methods such as
 * {@link #handleMapClick(double, double, boolean)} that take positions in tile
 * units. The only JavaFX part is the timer that {@link #start()} creates,
 * which lives in its own class, so the controller can be tested without
 * JavaFX.
 *
 * @author Jake
 * @version 2026
 */
public final class GameController implements GameListener {

    private static final double MAX_STEP_SECONDS = 0.1;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final long NO_FRAME_YET = -1;

    private final Game game;
    private final GameDisplay display;
    private final Consumer<Game> onGameOver;

    private FrameTimer timer;
    private Tower selectedTower;
    private TowerType buildType;
    private boolean paused;
    private long lastNanos = NO_FRAME_YET;
    private final List<Tower> firingTowers = new ArrayList<>();
    private final ControlGroups groups = new ControlGroups();


    /**
     * Constructs a controller for a game and the screen that shows it, and
     * registers it with the game to hear when the game ends.
     *
     * @param game       the game to control; must not be null
     * @param display    the screen that shows the game; must not be null
     * @param onGameOver called once when the game ends, after the loop has
     *                   stopped; must not be null
     * @throws NullPointerException if any argument is null
     */
    public GameController(final Game game, final GameDisplay display, final Consumer<Game> onGameOver) {
        this.game = Objects.requireNonNull(game, "game must not be null");
        this.display = Objects.requireNonNull(display, "display must not be null");
        this.onGameOver = Objects.requireNonNull(onGameOver, "onGameOver must not be null");
        game.addListener(this);
        display.showGroups(groups);
    }


    /**
     * Constructs a controller for a game shown on a {@link GameView}, and
     * attaches it to the screen's input hooks.
     *
     * @param game       the game to control; must not be null
     * @param screen     the screen that shows the game; must not be null
     * @param onGameOver called once when the game ends, after the loop has
     *                   stopped; must not be null
     * @return the new controller, already attached to the screen
     * @throws NullPointerException if any argument is null
     */
    public static GameController connect(final Game game, final GameView screen,
                                         final Consumer<Game> onGameOver) {
        final GameController controller = new GameController(game, screen, onGameOver);
        screen.setOnMapClicked(controller::handleMapClick);
        screen.setOnBuildTypeChosen(controller::chooseBuildType);
        screen.setOnActiveChanged(controller::setSelectedActive);
        screen.setOnUpgrade(controller::upgradeSelected);
        screen.setOnPause(controller::togglePause);
        screen.setOnAssignGroup(controller::assignSelected);
        screen.setOnGroupToggled(controller::toggleGroup);
        screen.setOnAllToggled(controller::toggleAll);
        screen.setOnFirePressed(controller::startFiring);
        screen.setOnFireReleased(controller::stopFiring);
        return controller;
    }


    /**
     * Starts the game loop, which advances the game once per frame.
     *
     * <p>This needs the JavaFX toolkit to be running.
     */
    public void start() {
        if (timer == null) {
            timer = new FrameTimer(this::frame);
        }
        lastNanos = NO_FRAME_YET;
        timer.start();
    }


    /**
     * Stops the game loop. Does nothing if it was never started.
     */
    public void stop() {
        if (timer != null) {
            timer.stop();
        }
    }


    /**
     * Advances the game by the given time unless it is paused, then redraws the screen.
     *
     * @param deltaTime the time since the last update, in seconds; must not be negative
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    public void update(final double deltaTime) {
        if (!paused) {
            game.tick(deltaTime);
        }
        display.refresh();
    }


    /**
     * Responds to a click on the map.
     *
     * <p>A secondary (right) click aims the toggled towers at the spot
     * clicked, or the selected attack tower if no tower is toggled. A primary click on a tower selects it; with a tower type
     * chosen, a click on a tile tries to build there; and a click anywhere
     * else clears the selection. Clicks outside the map are ignored.
     *
     * @param tileX     the x position clicked, in tile units
     * @param tileY     the y position clicked, in tile units
     * @param secondary true for a secondary (right) click
     */
    public void handleMapClick(final double tileX, final double tileY, final boolean secondary) {
        final int column = (int) Math.floor(tileX);
        final int row = (int) Math.floor(tileY);
        if (!game.getMap().isInBounds(column, row)) {
            return;
        }

        if (secondary) {
            aim(tileX, tileY);
            return;
        }

        final Optional<Tower> tower = towerOn(column, row);
        if (tower.isPresent()) {
            clearBuildChoice();
            select(tower.get());
            return;
        }

        if (buildType != null) {
            build(buildType, game.getMap().getTile(column, row));
            return;
        }

        select(null);
    }


    /**
     * Clears the selected tower and the chosen tower type, and says so.
     */
    public void clearSelection() {
        clearBuildChoice();
        select(null);
        display.showStatus("Selection cleared.");
    }


    /**
     * Chooses the type of tower the next click on the map builds.
     *
     * @param type the type to build, or null to build nothing
     */
    public void chooseBuildType(final TowerType type) {
        buildType = type;
    }


    /**
     * Turns the selected tower's firing on or off. Does nothing if no tower is selected.
     *
     * @param active true to let the tower act, false to hold it
     */
    public void setSelectedActive(final boolean active) {
        if (selectedTower != null) {
            game.setActive(selectedTower, active);
        }
    }


    /**
     * Holds the trigger of every toggled tower, or of the selected attack
     * tower if no tower is toggled. Calling this again while the key is held,
     * as key repeat does, is harmless, and picks up any tower toggled on or
     * selected since.
     */
    public void startFiring() {
        for (final Tower tower : commandedTowers()) {
            game.setFiring(tower, true);
            if (!firingTowers.contains(tower)) {
                firingTowers.add(tower);
            }
        }
    }


    /**
     * Releases the trigger of every tower {@link #startFiring()} started.
     */
    public void stopFiring() {
        for (final Tower tower : firingTowers) {
            if (game.getEntities().contains(tower)) {
                game.setFiring(tower, false);
            }
        }
        firingTowers.clear();
    }


    /**
     * Returns whether any tower's trigger is being held through this controller.
     *
     * @return true between {@link #startFiring()} and {@link #stopFiring()}
     *         while an attack tower was toggled or selected
     */
    public boolean isFiring() {
        return !firingTowers.isEmpty();
    }


    /**
     * Puts the selected attack tower in a control group, or takes it out if
     * it is already in that group, and reports how it went.
     *
     * @param group the group number, from 1 to {@value ControlGroups#GROUP_COUNT}
     * @throws IllegalArgumentException if group is out of range
     */
    public void assignSelected(final int group) {
        ControlGroups.requireGroup(group);
        if (selectedTower == null) {
            display.showStatus("Select an attack tower to put it in a group.");
            return;
        }
        if (selectedTower.getType() != TowerType.ATTACKER) {
            display.showStatus("Scanners can't join a group.");
            return;
        }
        final String key = ControlGroups.keyName(group);
        if (groups.groupOf(selectedTower) == group) {
            groups.unassign(selectedTower);
            display.showStatus("Tower taken out of group " + key + ".");
        } else {
            groups.assign(selectedTower, group);
            display.showStatus("Tower added to group " + key + ".");
        }
        display.showGroups(groups);
        display.showSelectedTower(selectedTower);
    }


    /**
     * Toggles a control group on or off, and warns the player if they turned
     * on an empty group.
     *
     * @param group the group number, from 1 to {@value ControlGroups#GROUP_COUNT}
     * @throws IllegalArgumentException if group is out of range
     */
    public void toggleGroup(final int group) {
        ControlGroups.requireGroup(group);
        groups.toggle(group);
        final String key = ControlGroups.keyName(group);
        if (groups.isOn(group) && groups.sizeOf(group) == 0) {
            display.showStatus("Group " + key + " is empty. Select an attack tower and press Ctrl+"
                    + key + " to add it.");
        } else {
            display.showStatus("Group " + key + (groups.isOn(group) ? " on." : " off."));
        }
        display.showGroups(groups);
    }


    /**
     * Toggles "all attack towers" on or off.
     */
    public void toggleAll() {
        groups.toggleAll();
        display.showStatus(groups.isAllOn() ? "All attack towers on." : "All attack towers off.");
        display.showGroups(groups);
    }


    /**
     * Returns the player's control groups, read-only.
     *
     * @return the control groups, never null
     */
    public ControlGroupsView getGroups() {
        return groups;
    }


    /**
     * Returns the towers that right-clicks aim and the fire key fires right
     * now: the toggled towers, or, if none is toggled, the selected attack
     * tower.
     *
     * @return the commanded towers, possibly empty, never null
     */
    public List<Tower> commandedTowers() {
        final List<Tower> toggled = groups.toggledAmong(towers());
        if (!toggled.isEmpty()) {
            return toggled;
        }
        if (selectedTower != null && selectedTower.getType() == TowerType.ATTACKER) {
            return List.of(selectedTower);
        }
        return List.of();
    }


    /**
     * Upgrades the selected tower if the player can, and reports how it went.
     * Does nothing if no tower is selected.
     */
    public void upgradeSelected() {
        if (selectedTower == null) {
            return;
        }
        if (game.upgradeTower(selectedTower)) {
            display.showStatus("Tower upgraded to level " + selectedTower.getLevel() + ".");
        } else {
            display.showStatus("Can't upgrade that tower right now.");
        }
        display.showSelectedTower(selectedTower);
    }


    /**
     * Pauses the game, or resumes it if it is paused.
     */
    public void togglePause() {
        paused = !paused;
        display.showPaused(paused);
        display.showStatus(paused ? "Paused." : "");
    }


    /**
     * Returns the tower the player has selected.
     *
     * @return the selected tower, or null if none is selected
     */
    public Tower getSelectedTower() {
        return selectedTower;
    }


    /**
     * Returns the type of tower the next click on the map builds.
     *
     * @return the chosen tower type, or null if none is chosen
     */
    public TowerType getBuildType() {
        return buildType;
    }


    /**
     * Returns whether the game is paused.
     *
     * @return true if the game is paused
     */
    public boolean isPaused() {
        return paused;
    }


    /**
     * Does nothing; the screen shows cash itself.
     *
     * @param cash the player's new total cash
     */
    @Override
    public void onCashChanged(final int cash) {
        // the screen listens for this itself
    }


    /**
     * Does nothing; the screen shows health itself.
     *
     * @param health the player's new health
     */
    @Override
    public void onHealthChanged(final int health) {
        // the screen listens for this itself
    }


    /**
     * Stops the game loop and passes the finished game on.
     */
    @Override
    public void onGameOver() {
        stop();
        onGameOver.accept(game);
    }


    private void frame(final long now) {
        if (lastNanos == NO_FRAME_YET) {
            lastNanos = now;
        }
        final double deltaTime = Math.min((now - lastNanos) / NANOS_PER_SECOND, MAX_STEP_SECONDS);
        lastNanos = now;
        update(deltaTime);
    }


    private void build(final TowerType type, final Tile tile) {
        final PlacementResult result = game.canPlace(type, tile);
        if (result != PlacementResult.OK) {
            display.showStatus(placementMessage(result));
            return;
        }
        game.placeTower(type, tile);
        clearBuildChoice();
        towerOn(tile.getX(), tile.getY()).ifPresent(this::select);
        display.showStatus(placementMessage(PlacementResult.OK));
    }


    private static String placementMessage(final PlacementResult result) {
        return switch (result) {
            case OK -> "Tower built.";
            case NOT_BUILDABLE -> "Towers can't be built on the path.";
            case OCCUPIED -> "There is already a tower there.";
            case CANT_AFFORD -> "Not enough cash for that tower.";
            case GAME_OVER -> "The game is over.";
        };
    }


    private void aim(final double tileX, final double tileY) {
        final List<Tower> commanded = commandedTowers();
        if (commanded.isEmpty()) {
            if (selectedTower != null && selectedTower.getType() != TowerType.ATTACKER) {
                display.showStatus("Scanners don't aim.");
            } else {
                display.showStatus("Select an attack tower or toggle a group to aim.");
            }
            return;
        }
        for (final Tower tower : commanded) {
            game.setAim(tower, tileX, tileY);
        }
        if (commanded.size() == 1) {
            display.showStatus("Aim set. Hold Space to fire.");
        } else {
            display.showStatus(commanded.size() + " towers aimed. Hold Space to fire.");
        }
    }


    private List<Tower> towers() {
        final List<Tower> towers = new ArrayList<>();
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Tower tower) {
                towers.add(tower);
            }
        }
        return towers;
    }


    private void select(final Tower tower) {
        selectedTower = tower;
        display.showSelectedTower(tower);
    }


    private void clearBuildChoice() {
        buildType = null;
        display.clearBuildChoice();
    }


    private Optional<Tower> towerOn(final int column, final int row) {
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Tower tower
                    && (int) Math.floor(tower.getX()) == column
                    && (int) Math.floor(tower.getY()) == row) {
                return Optional.of(tower);
            }
        }
        return Optional.empty();
    }
}
