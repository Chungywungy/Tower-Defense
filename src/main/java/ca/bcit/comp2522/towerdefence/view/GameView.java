package ca.bcit.comp2522.towerdefence.view;

import ca.bcit.comp2522.towerdefence.controller.ControlGroups;
import ca.bcit.comp2522.towerdefence.controller.ControlGroupsView;
import ca.bcit.comp2522.towerdefence.controller.GameDisplay;
import ca.bcit.comp2522.towerdefence.model.Explosion;
import ca.bcit.comp2522.towerdefence.model.GameListener;
import ca.bcit.comp2522.towerdefence.model.GameMap;
import ca.bcit.comp2522.towerdefence.model.GameState;
import ca.bcit.comp2522.towerdefence.model.Shot;
import ca.bcit.comp2522.towerdefence.model.Tower;
import ca.bcit.comp2522.towerdefence.model.TowerType;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The screen the game is played on: the stats bar, the map and the side panel.
 *
 * <p>This class builds the widgets and shows what it is told to; it decides
 * nothing. It sees the game only as a read-only {@link GameState}, so it
 * cannot change it. Input is passed on through hooks such as
 * {@link #setOnMapClicked(MapClickHandler)}, which the controller attaches
 * to, and the controller tells the screen what to show through
 * {@link GameDisplay}. The screen also listens to the game for cash and
 * health changes so the stats bar stays current, and for shots and
 * explosions so the map can draw tracers and flashes.
 *
 * <p>The look comes from {@code /styles/game.css}: a dark control-room theme
 * with teal accents, gold for money and red for health.
 *
 * <p>The screen fits any window from its design size upward. The map takes
 * all the space the panels leave and redraws at that size, and the text,
 * panels, cards and icons grow with the window (see {@link UiScale}).
 *
 * <p>Controls: pick a tower card on the right and click an empty tile to build
 * it. Click a tower to select it and change its settings. With an attack
 * tower selected, right-click the map to aim it and hold Space to fire.
 * Press Esc to clear the selection, and press P to pause.
 *
 * <p>Control groups: with an attack tower selected, press Ctrl and a number
 * key, or one of the tower panel's group buttons, to put it in that group.
 * Press a number key, or click a group chip in the bottom bar, to toggle that
 * group on or off; ~ or the ALL chip toggles every attack tower. While any
 * group is on, right-clicks aim the toggled towers and Space, or holding the
 * FIRE button, fires them.
 *
 * <p>None of the controls can take keyboard focus, so a key the game uses
 * can never press a focused button instead.
 *
 * @author Fawaz
 * @author Jake
 * @version 2026
 */
public final class GameView implements GameDisplay, GameListener {

    private static final String STYLESHEET = "/styles/game.css";

    /** The smallest a map tile is drawn, in pixels; it grows with the window. */
    private static final double MIN_TILE_SIZE = 56;
    private static final double PANEL_WIDTH = 200;
    private static final double CARD_SIZE = 88;
    private static final double CARD_ICON_SIZE = 44;
    private static final double GAP = 8;
    private static final double SECTION_GAP = 10;
    private static final double CHIP_GAP = 6;
    private static final int GROUPS_PER_ROW = 5;

    /** Marks a group chip whose group has no towers. */
    private static final PseudoClass EMPTY = PseudoClass.getPseudoClass("empty");

    private static final Color COIN = Color.web("#e8c35a");
    private static final Color COIN_EDGE = Color.web("#a8862c");
    private static final Color HEALTH = Color.web("#e0524a");
    private static final Color PEOPLE = Color.web("#5fd9a8");
    private static final Color ICON_LIGHT = Color.web("#d8e6e1");
    private static final double ICON_SIZE = 14;

    private final GameState game;
    private final MapCanvas canvas;
    private final BorderPane root;

    private final Label cashLabel = new Label();
    private final Label healthLabel = new Label();
    private final Label waveLabel = new Label();
    private final Label statusLabel = new Label();
    private final Button pauseButton = new Button();

    private final ToggleGroup palette = new ToggleGroup();
    private final GridPane cards = new GridPane();
    private final List<Canvas> cardIcons = new ArrayList<>();
    private final List<ToggleButton> cardButtons = new ArrayList<>();
    private final List<Node> scaledIcons = new ArrayList<>();
    private final List<HBox> chips = new ArrayList<>();
    private HBox statsBar;
    private VBox sidePanel;
    private HBox actions;

    private final VBox towerPanel = new VBox(GAP);
    private final Label towerTitle = new Label();
    private final ToggleButton holdFireButton = new ToggleButton("Hold fire");
    private final Button upgradeButton = new Button();
    private final Label aimLabel = new Label();
    private final VBox groupPanel = new VBox(GAP / 2);
    private final GridPane assignButtons = new GridPane();
    private final List<ToggleButton> assignToggles = new ArrayList<>();

    private final List<ToggleButton> groupChips = new ArrayList<>();
    private final ToggleButton allChip = new ToggleButton("ALL");
    private final Button fireButton = new Button("FIRE");
    private HBox groupBar;

    private MapClickHandler onMapClicked = (tileX, tileY, secondary) -> { };
    private Consumer<TowerType> onBuildTypeChosen = type -> { };
    private Consumer<Boolean> onActiveChanged = active -> { };
    private Runnable onUpgrade = () -> { };
    private Runnable onPause = () -> { };
    private IntConsumer onAssignGroup = group -> { };
    private IntConsumer onGroupToggled = group -> { };
    private Runnable onAllToggled = () -> { };
    private Runnable onFirePressed = () -> { };
    private Runnable onFireReleased = () -> { };

    private ControlGroupsView groups;

    private Tower shownTower;
    private boolean updatingPanel;
    private boolean paused;
    private double scale = 1.0;


    /**
     * Receives clicks on the map, in tile units.
     */
    @FunctionalInterface
    public interface MapClickHandler {

        /**
         * Called when the player clicks the map.
         *
         * @param tileX     the x position clicked, in tile units
         * @param tileY     the y position clicked, in tile units
         * @param secondary true for a secondary (right) click
         */
        void onMapClicked(double tileX, double tileY, boolean secondary);
    }


    /**
     * Builds the screen for a game.
     *
     * @param game the game to show, read-only; must not be null
     * @throws NullPointerException if game is null
     */
    public GameView(final GameState game) {
        this.game = Objects.requireNonNull(game, "game must not be null");

        final GameMap map = game.getMap();
        this.canvas = new MapCanvas(map.getWidth(), map.getHeight(), MIN_TILE_SIZE);
        canvas.setOnMouseClicked(event -> onMapClicked.onMapClicked(
                canvas.toTileX(event.getX()),
                canvas.toTileY(event.getY()),
                event.getButton() == MouseButton.SECONDARY));

        final StackPane mapFrame = new StackPane(canvas);
        mapFrame.getStyleClass().add("map-frame");

        this.root = new BorderPane();
        root.getStyleClass().add("game-root");
        root.setTop(buildStatsBar());
        root.setCenter(mapFrame);
        root.setRight(buildSidePanel());
        root.setBottom(buildStatusBar());
        addStylesheet();

        game.addListener(this);
        onCashChanged(game.getCash());
        onHealthChanged(game.getHealth());
        showPaused(false);
        showSelectedTower(null);
        UiScale.track(root, this::applyScale);
        refresh();
    }


    /**
     * Returns the root node to put in a scene.
     *
     * @return the screen's root node, never null
     */
    public Parent getRoot() {
        return root;
    }


    /**
     * Sets what happens when the player clicks the map.
     *
     * @param handler receives each click; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnMapClicked(final MapClickHandler handler) {
        this.onMapClicked = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player picks a tower type to build, or unpicks it.
     *
     * @param handler receives the chosen type, or null when none is chosen; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnBuildTypeChosen(final Consumer<TowerType> handler) {
        this.onBuildTypeChosen = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player holds or releases the selected tower's fire.
     *
     * @param handler receives true when the tower should act, false when it should hold; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnActiveChanged(final Consumer<Boolean> handler) {
        this.onActiveChanged = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player presses the upgrade button.
     *
     * @param handler runs on each press; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnUpgrade(final Runnable handler) {
        this.onUpgrade = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player presses the pause button.
     *
     * @param handler runs on each press; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnPause(final Runnable handler) {
        this.onPause = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player asks to put the selected tower in a group.
     *
     * @param handler receives the group number, from 1 to {@value ControlGroups#GROUP_COUNT}; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnAssignGroup(final IntConsumer handler) {
        this.onAssignGroup = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player clicks a group chip.
     *
     * @param handler receives the group number, from 1 to {@value ControlGroups#GROUP_COUNT}; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnGroupToggled(final IntConsumer handler) {
        this.onGroupToggled = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player clicks the ALL chip.
     *
     * @param handler runs on each click; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnAllToggled(final Runnable handler) {
        this.onAllToggled = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player presses the FIRE button down.
     *
     * @param handler runs on each press; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnFirePressed(final Runnable handler) {
        this.onFirePressed = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Sets what happens when the player lets go of the FIRE button.
     *
     * @param handler runs on each release; must not be null
     * @throws NullPointerException if handler is null
     */
    public void setOnFireReleased(final Runnable handler) {
        this.onFireReleased = Objects.requireNonNull(handler, "handler must not be null");
    }


    /**
     * Shows a message in the status bar.
     *
     * @param message the message to show
     */
    @Override
    public void showStatus(final String message) {
        statusLabel.setText(message);
    }


    /**
     * Shows the tower panel for a tower, or hides it.
     *
     * @param tower the tower to show, or null to hide the panel
     */
    @Override
    public void showSelectedTower(final Tower tower) {
        shownTower = tower;
        towerPanel.setVisible(tower != null);
        if (tower == null) {
            return;
        }

        updatingPanel = true;
        final String name = tower.getType() == TowerType.ATTACKER ? "attack tower" : "scanner";
        towerTitle.setText("Selected: " + name + " · lv " + tower.getLevel());
        holdFireButton.setSelected(!tower.isActive());
        groupPanel.setVisible(tower.getType() == TowerType.ATTACKER);
        groupPanel.setManaged(tower.getType() == TowerType.ATTACKER);
        updatingPanel = false;

        refreshGroups();
        refreshUpgradeButton();
        refreshAimLabel();
    }


    /**
     * Unpicks the tower card in the build palette.
     */
    @Override
    public void clearBuildChoice() {
        palette.selectToggle(null);
    }


    /**
     * Shows whether the game is paused on the pause button: a play icon while
     * paused, a pause icon while running.
     *
     * @param paused true if the game is paused
     */
    @Override
    public void showPaused(final boolean paused) {
        this.paused = paused;
        final Node icon = paused ? playIcon() : pauseIcon();
        icon.setScaleX(scale);
        icon.setScaleY(scale);
        pauseButton.setGraphic(new Group(icon));
    }


    /**
     * Shows the control groups on the group chips and the tower panel's
     * group buttons, and keeps them for the map to mark grouped and toggled
     * towers on each redraw.
     *
     * @param groups the control groups, read-only; must not be null
     * @throws NullPointerException if groups is null
     */
    @Override
    public void showGroups(final ControlGroupsView groups) {
        this.groups = Objects.requireNonNull(groups, "groups must not be null");
        refreshGroups();
    }


    /**
     * Redraws the map and updates the wave number and the tower panel's aim.
     */
    @Override
    public void refresh() {
        waveLabel.setText("Wave " + game.getWave() + " / " + game.getWaveCount());
        refreshAimLabel();
        canvas.draw(game, shownTower, groups);
    }


    /**
     * Shows the player's new cash, and whether the shown tower's upgrade is now affordable.
     *
     * @param cash the player's new total cash
     */
    @Override
    public void onCashChanged(final int cash) {
        cashLabel.setText("$" + cash);
        refreshUpgradeButton();
    }


    /**
     * Shows the player's new health.
     *
     * @param health the player's new health
     */
    @Override
    public void onHealthChanged(final int health) {
        healthLabel.setText(String.valueOf(health));
    }


    /**
     * Draws a shot's tracer, and a flash where it hit.
     *
     * @param shot where the shot went and whether it hit
     */
    @Override
    public void onShot(final Shot shot) {
        canvas.addShot(shot);
    }


    /**
     * Draws a shell's explosion.
     *
     * @param explosion where the shell exploded and how far it reached
     */
    @Override
    public void onExplosion(final Explosion explosion) {
        canvas.addExplosion(explosion);
    }


    /**
     * Does nothing; the controller handles the end of the game.
     */
    @Override
    public void onGameOver() {
        // the controller switches screens
    }


    // ---- layout ----

    private HBox buildStatsBar() {
        final Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        pauseButton.getStyleClass().add("round-button");
        pauseButton.setOnAction(event -> onPause.run());
        pauseButton.setFocusTraversable(false);

        statsBar = new HBox(GAP,
                chip(coinIcon(), cashLabel),
                chip(healthIcon(), healthLabel),
                chip(peopleIcon(), waveLabel),
                spacer,
                pauseButton);
        statsBar.getStyleClass().add("stats-bar");
        statsBar.setAlignment(Pos.CENTER_LEFT);
        return statsBar;
    }


    /**
     * Builds a stats chip. The icon sits in a {@link Group} so that scaling it
     * also makes room for it in the layout.
     */
    private HBox chip(final Node icon, final Label value) {
        value.getStyleClass().add("chip-value");
        scaledIcons.add(icon);
        final HBox chip = new HBox(CHIP_GAP, new Group(icon), value);
        chip.getStyleClass().add("chip");
        chip.setAlignment(Pos.CENTER_LEFT);
        chips.add(chip);
        return chip;
    }


    private VBox buildSidePanel() {
        cards.setHgap(GAP);
        cards.setVgap(GAP);
        int index = 0;
        for (final TowerType type : TowerType.values()) {
            cards.add(towerCard(type), index % 2, index / 2);
            index++;
        }
        palette.selectedToggleProperty().addListener((observable, oldToggle, newToggle) ->
                onBuildTypeChosen.accept(newToggle == null ? null : (TowerType) newToggle.getUserData()));

        towerTitle.getStyleClass().add("section-label");

        holdFireButton.getStyleClass().add("action-button");
        holdFireButton.setFocusTraversable(false);
        holdFireButton.setMaxWidth(Double.MAX_VALUE);
        holdFireButton.setOnAction(event -> {
            if (!updatingPanel) {
                onActiveChanged.accept(!holdFireButton.isSelected());
            }
        });

        upgradeButton.getStyleClass().add("upgrade-button");
        upgradeButton.setFocusTraversable(false);
        upgradeButton.setMaxWidth(Double.MAX_VALUE);
        upgradeButton.setOnAction(event -> onUpgrade.run());

        HBox.setHgrow(holdFireButton, Priority.ALWAYS);
        HBox.setHgrow(upgradeButton, Priority.ALWAYS);
        actions = new HBox(GAP / 2, holdFireButton, upgradeButton);

        aimLabel.getStyleClass().add("hint");
        aimLabel.setWrapText(true);

        buildGroupPanel();
        towerPanel.getChildren().setAll(towerTitle, actions, aimLabel, groupPanel);

        final Label buildLabel = new Label("Build");
        buildLabel.getStyleClass().add("section-label");
        final Region divider = new Region();
        divider.getStyleClass().add("divider");

        sidePanel = new VBox(SECTION_GAP, buildLabel, cards, divider, towerPanel);
        sidePanel.getStyleClass().add("side-panel");
        sidePanel.setPrefWidth(PANEL_WIDTH);
        sidePanel.setMinWidth(PANEL_WIDTH);
        return sidePanel;
    }


    /**
     * Builds a square card for one tower type: its drawing, its name and its price.
     */
    private ToggleButton towerCard(final TowerType type) {
        final Canvas icon = new Canvas(CARD_ICON_SIZE, CARD_ICON_SIZE);
        MapCanvas.drawTowerIcon(icon.getGraphicsContext2D(), type, CARD_ICON_SIZE);

        final Label name = new Label(type == TowerType.ATTACKER ? "Attack" : "Scanner");
        name.getStyleClass().add("card-name");
        final Label price = new Label("$" + game.getTowerPrice(type));
        price.getStyleClass().add("card-price");

        final VBox content = new VBox(2, icon, name, price);
        content.setAlignment(Pos.CENTER);

        final ToggleButton card = new ToggleButton();
        card.setGraphic(content);
        card.getStyleClass().add("tower-card");
        card.setUserData(type);
        card.setToggleGroup(palette);
        card.setFocusTraversable(false);
        card.setPrefSize(CARD_SIZE, CARD_SIZE);
        card.setMinSize(CARD_SIZE, CARD_SIZE);
        cardIcons.add(icon);
        cardButtons.add(card);
        return card;
    }


    /**
     * Builds the tower panel's group buttons, two rows of five, which put the
     * selected attack tower in a group, or take it out if it is in that group.
     */
    private void buildGroupPanel() {
        assignButtons.setHgap(GAP / 2);
        assignButtons.setVgap(GAP / 2);
        for (int group = 1; group <= ControlGroups.GROUP_COUNT; group++) {
            final int number = group;
            final ToggleButton button = new ToggleButton(ControlGroups.keyName(group));
            button.getStyleClass().add("group-button");
            button.setFocusTraversable(false);
            button.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(button, Priority.ALWAYS);
            button.setOnAction(event -> {
                if (!updatingPanel) {
                    onAssignGroup.accept(number);
                    refreshGroups();
                }
            });
            assignButtons.add(button, (group - 1) % GROUPS_PER_ROW, (group - 1) / GROUPS_PER_ROW);
            assignToggles.add(button);
        }
        final Label groupLabel = new Label("Control group (Ctrl+number)");
        groupLabel.getStyleClass().add("section-label");
        groupPanel.getChildren().setAll(groupLabel, assignButtons);
    }


    /**
     * Builds the bottom bar: the status message on the left, and the control
     * group chips, the ALL chip and the FIRE button on the right.
     */
    private HBox buildStatusBar() {
        statusLabel.getStyleClass().add("status-text");
        statusLabel.setText("Allies who get through earn cash. Intruders who get through cost health. "
                + "Select an attack tower, right-click to aim, hold Space to fire.");
        statusLabel.setMinWidth(0);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        groupBar = new HBox(CHIP_GAP);
        groupBar.setAlignment(Pos.CENTER_RIGHT);
        for (int group = 1; group <= ControlGroups.GROUP_COUNT; group++) {
            final int number = group;
            final ToggleButton chip = new ToggleButton(ControlGroups.keyName(group));
            chip.getStyleClass().add("group-chip");
            chip.setFocusTraversable(false);
            chip.setOnAction(event -> {
                onGroupToggled.accept(number);
                refreshGroups();
            });
            groupChips.add(chip);
            groupBar.getChildren().add(chip);
        }
        allChip.getStyleClass().add("group-chip");
        allChip.setFocusTraversable(false);
        allChip.setOnAction(event -> {
            onAllToggled.run();
            refreshGroups();
        });

        fireButton.getStyleClass().add("fire-button");
        fireButton.setFocusTraversable(false);
        fireButton.setOnMousePressed(event -> onFirePressed.run());
        fireButton.setOnMouseReleased(event -> onFireReleased.run());

        groupBar.getChildren().addAll(allChip, fireButton);
        for (final Node child : groupBar.getChildren()) {
            ((Region) child).setMinWidth(Region.USE_PREF_SIZE);
        }
        groupBar.setMinWidth(Region.USE_PREF_SIZE);

        final HBox bar = new HBox(GAP, statusLabel, groupBar);
        bar.getStyleClass().add("status-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }


    /**
     * Resizes everything that doesn't follow the root's font size: the side
     * panel, the cards and their drawings, the icons and the gaps. Text,
     * padding and corners follow the font size through the stylesheet.
     */
    private void applyScale(final double newScale) {
        this.scale = newScale;
        root.setStyle(UiScale.fontStyle(newScale));

        sidePanel.setPrefWidth(PANEL_WIDTH * newScale);
        sidePanel.setMinWidth(PANEL_WIDTH * newScale);
        sidePanel.setSpacing(SECTION_GAP * newScale);
        towerPanel.setSpacing(GAP * newScale);
        cards.setHgap(GAP * newScale);
        cards.setVgap(GAP * newScale);
        actions.setSpacing(GAP / 2 * newScale);
        groupPanel.setSpacing(GAP / 2 * newScale);
        assignButtons.setHgap(GAP / 2 * newScale);
        assignButtons.setVgap(GAP / 2 * newScale);
        groupBar.setSpacing(CHIP_GAP * newScale);
        statsBar.setSpacing(GAP * newScale);
        for (final HBox chip : chips) {
            chip.setSpacing(CHIP_GAP * newScale);
        }

        for (int i = 0; i < cardButtons.size(); i++) {
            cardButtons.get(i).setPrefSize(CARD_SIZE * newScale, CARD_SIZE * newScale);
            cardButtons.get(i).setMinSize(CARD_SIZE * newScale, CARD_SIZE * newScale);
            final Canvas icon = cardIcons.get(i);
            final double iconSize = CARD_ICON_SIZE * newScale;
            icon.setWidth(iconSize);
            icon.setHeight(iconSize);
            icon.getGraphicsContext2D().clearRect(0, 0, iconSize, iconSize);
            MapCanvas.drawTowerIcon(icon.getGraphicsContext2D(),
                    (TowerType) cardButtons.get(i).getUserData(), iconSize);
        }

        for (final Node icon : scaledIcons) {
            icon.setScaleX(newScale);
            icon.setScaleY(newScale);
        }
        showPaused(paused);
    }


    private void addStylesheet() {
        final URL stylesheet = GameView.class.getResource(STYLESHEET);
        if (stylesheet != null) {
            root.getStylesheets().add(stylesheet.toExternalForm());
        }
    }


    // ---- icons ----

    private static Node coinIcon() {
        final Circle coin = new Circle(ICON_SIZE / 2, COIN);
        coin.setStroke(COIN_EDGE);
        coin.setStrokeWidth(1.5);
        return coin;
    }


    private static Node healthIcon() {
        final SVGPath shield = new SVGPath();
        shield.setContent("M7 0 L14 3 L14 8 C14 12 10.5 15 7 16 C3.5 15 0 12 0 8 L0 3 Z");
        shield.setFill(HEALTH);
        return shield;
    }


    private static Node peopleIcon() {
        final Circle front = new Circle(4, PEOPLE);
        final Circle back = new Circle(4, PEOPLE);
        back.setOpacity(0.55);
        final HBox pair = new HBox(-2, back, front);
        pair.setAlignment(Pos.CENTER);
        return pair;
    }


    private static Node pauseIcon() {
        final Rectangle left = new Rectangle(4, 12, ICON_LIGHT);
        final Rectangle right = new Rectangle(4, 12, ICON_LIGHT);
        final HBox bars = new HBox(3, left, right);
        bars.setAlignment(Pos.CENTER);
        return bars;
    }


    private static Node playIcon() {
        final Polygon triangle = new Polygon(0, 0, 11, 6.5, 0, 13);
        triangle.setFill(ICON_LIGHT);
        return triangle;
    }


    // ---- the tower panel ----

    private void refreshUpgradeButton() {
        if (shownTower == null) {
            return;
        }
        if (!shownTower.canUpgrade()) {
            upgradeButton.setText("Max level");
            upgradeButton.setDisable(true);
            return;
        }
        final int price = shownTower.getUpgradePrice();
        upgradeButton.setText("Upgrade $" + price);
        upgradeButton.setDisable(game.getCash() < price);
    }


    /**
     * Matches the group chips and the tower panel's group buttons to the
     * control groups: a chip is lit while its group is on and dimmed while
     * its group is empty, and the shown tower's group button is lit.
     */
    private void refreshGroups() {
        if (groups == null) {
            return;
        }
        for (int group = 1; group <= ControlGroups.GROUP_COUNT; group++) {
            final ToggleButton chip = groupChips.get(group - 1);
            chip.setSelected(groups.isOn(group));
            chip.pseudoClassStateChanged(EMPTY, groups.sizeOf(group) == 0);
        }
        allChip.setSelected(groups.isAllOn());

        final boolean wasUpdating = updatingPanel;
        updatingPanel = true;
        final int shownGroup = shownTower == null ? ControlGroups.NO_GROUP : groups.groupOf(shownTower);
        for (int group = 1; group <= ControlGroups.GROUP_COUNT; group++) {
            assignToggles.get(group - 1).setSelected(group == shownGroup);
        }
        updatingPanel = wasUpdating;
    }


    private void refreshAimLabel() {
        if (shownTower == null) {
            return;
        }
        if (shownTower.getType() == TowerType.SCANNER) {
            aimLabel.setText("Reveals everyone in range. Identities fade once people leave it.");
        } else if (shownTower.isFiring()) {
            aimLabel.setText("Firing.");
        } else if (groups != null && groups.isToggled(shownTower)) {
            aimLabel.setText("Its group is on: right-clicks aim the group and Space fires it.");
        } else if (!shownTower.hasAim()) {
            aimLabel.setText("Not aimed. Right-click the map to aim, then hold Space to fire.");
        } else {
            aimLabel.setText("Aimed. Hold Space to fire.");
        }
    }
}