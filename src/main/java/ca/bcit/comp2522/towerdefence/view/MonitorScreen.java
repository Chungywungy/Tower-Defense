package ca.bcit.comp2522.towerdefence.view;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * A security monitor on the overseer's console, used for the screens around
 * the game: the main menu, defeat and victory.
 *
 * <p>The monitor has a bezel, a screen with scanlines, and a camera header
 * with a blinking recording light and a live clock. Its {@link Mood} sets the
 * screen's colours: teal for normal, red for an alert, green for all clear.
 * A cracked monitor has shattered glass drawn over the screen and static
 * behind it.
 *
 * <p>The monitor fits any window from its design size upward: the screen,
 * text and bezel grow with the window (see {@link UiScale}), and the
 * scanlines, static and cracks are redrawn at the new size so they stay sharp.
 *
 * <p>The header's blinking and clock run on timers, so call {@link #stop()}
 * when the monitor is taken off screen.
 *
 * @author Fawaz
 * @version 2026
 */
public final class MonitorScreen {

    /**
     * The monitor's colour scheme.
     */
    public enum Mood {

        /** Teal: the camera feed is running normally. */
        NORMAL("mood-normal"),

        /** Red: something has gone wrong. */
        ALERT("mood-alert"),

        /** Green: everything is under control. */
        CLEAR("mood-clear");

        private final String styleClass;

        Mood(final String styleClass) {
            this.styleClass = styleClass;
        }
    }

    private static final String STYLESHEET = "/styles/monitor.css";

    private static final double SCREEN_WIDTH = 760;
    private static final double SCREEN_HEIGHT = 440;
    private static final double SCREEN_PADDING = 18;
    private static final double CONTENT_GAP = 14;

    private static final Color SCANLINE = Color.rgb(0, 0, 0, 0.18);
    private static final int SCANLINE_SPACING = 3;

    private static final Color CRACK = Color.rgb(235, 240, 238, 0.75);
    private static final Color CRACK_SHADOW = Color.rgb(0, 0, 0, 0.5);
    private static final Color SHATTER = Color.rgb(235, 240, 238, 0.18);
    private static final double IMPACT_X = 0.8;
    private static final double IMPACT_Y = 0.2;
    private static final int CRACK_RAYS = 11;
    private static final int CRACK_SEGMENTS = 6;
    private static final double CRACK_WOBBLE = 0.22;
    private static final double[] CRACK_RINGS = {28, 64, 120};
    private static final double SHATTER_RADIUS = 14;
    private static final long CRACK_SEED = 2522;

    private static final int STATIC_SPECKS = 2200;
    private static final double STATIC_MAX_ALPHA = 0.12;
    private static final long STATIC_SEED = 13;

    private static final double REC_DOT_RADIUS = 5;
    private static final double POWER_LIGHT_RADIUS = 4;
    private static final double HEADER_GAP = 6;
    private static final double BEZEL_GAP = 10;
    private static final Duration BLINK_PERIOD = Duration.millis(600);
    private static final Duration CLOCK_PERIOD = Duration.seconds(1);
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final StackPane root;
    private final StackPane screen;
    private final BorderPane feed;
    private final HBox header;
    private final VBox centre;
    private final VBox bezel;
    private final Circle recDot;
    private final Circle powerLight;
    private final List<Layer> layers;
    private final Timeline blink;
    private final Timeline clock;


    /**
     * Builds a monitor showing the given content.
     *
     * @param cameraLabel the camera name in the header, such as "CAM 01 · MAIN GATE"; must not be null
     * @param mood        the screen's colour scheme; must not be null
     * @param cracked     true to draw shattered glass and static over the screen
     * @param content     what the screen shows, centred; must not be null
     * @throws NullPointerException if any argument is null
     */
    public MonitorScreen(final String cameraLabel, final Mood mood, final boolean cracked, final Node content) {
        Objects.requireNonNull(cameraLabel, "cameraLabel must not be null");
        Objects.requireNonNull(mood, "mood must not be null");
        Objects.requireNonNull(content, "content must not be null");

        this.recDot = new Circle(REC_DOT_RADIUS);
        recDot.getStyleClass().add("rec-dot");
        final Label recLabel = new Label("REC");
        final Label camera = new Label(cameraLabel);
        final Label time = new Label(now());
        final Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        this.header = new HBox(HEADER_GAP, recDot, recLabel, spacer, camera, new Label("·"), time);
        header.getStyleClass().add("monitor-header");
        header.setAlignment(Pos.CENTER_LEFT);

        this.centre = new VBox(CONTENT_GAP, content);
        centre.setAlignment(Pos.CENTER);

        this.feed = new BorderPane();
        feed.setTop(header);
        feed.setCenter(centre);
        feed.setPadding(new Insets(SCREEN_PADDING));

        this.screen = new StackPane();
        screen.getStyleClass().addAll("monitor-screen", mood.styleClass);
        this.layers = new ArrayList<>();
        if (cracked) {
            addLayer(MonitorScreen::drawStatic);
        }
        screen.getChildren().add(feed);
        addLayer(MonitorScreen::drawScanlines);
        if (cracked) {
            addLayer(MonitorScreen::drawCracks);
        }

        this.powerLight = new Circle(POWER_LIGHT_RADIUS);
        powerLight.getStyleClass().add(mood == Mood.ALERT ? "power-light-alert" : "power-light");
        final Label brand = new Label("OVERSEER CONSOLE");
        brand.getStyleClass().add("bezel-label");
        final HBox bezelFooter = new HBox(8, brand, powerLight);
        bezelFooter.setAlignment(Pos.CENTER_RIGHT);

        this.bezel = new VBox(BEZEL_GAP, screen, bezelFooter);
        bezel.getStyleClass().add("monitor-bezel");
        bezel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        this.root = new StackPane(bezel);
        root.getStyleClass().add("monitor-room");
        addStylesheet();
        UiScale.track(root, this::applyScale);

        this.blink = new Timeline(new KeyFrame(BLINK_PERIOD, event -> recDot.setVisible(!recDot.isVisible())));
        blink.setCycleCount(Timeline.INDEFINITE);
        this.clock = new Timeline(new KeyFrame(CLOCK_PERIOD, event -> time.setText(now())));
        clock.setCycleCount(Timeline.INDEFINITE);
        blink.play();
        clock.play();
    }


    /**
     * Returns the root node to put in a scene.
     *
     * @return the monitor's root node, never null
     */
    public Parent getRoot() {
        return root;
    }


    /**
     * Stops the blinking light and the clock. Call this when the monitor is
     * taken off screen.
     */
    public void stop() {
        blink.stop();
        clock.stop();
    }


    /**
     * Resizes the screen and everything on it for a new scale, and redraws
     * the scanlines, static and cracks at the new size. Text, padding and
     * corners follow the root's font size through the stylesheet.
     */
    private void applyScale(final double scale) {
        root.setStyle(UiScale.fontStyle(scale));

        final double width = SCREEN_WIDTH * scale;
        final double height = SCREEN_HEIGHT * scale;
        screen.setMinSize(width, height);
        screen.setMaxSize(width, height);
        feed.setPadding(new Insets(SCREEN_PADDING * scale));
        header.setSpacing(HEADER_GAP * scale);
        centre.setSpacing(CONTENT_GAP * scale);
        bezel.setSpacing(BEZEL_GAP * scale);
        recDot.setRadius(REC_DOT_RADIUS * scale);
        powerLight.setRadius(POWER_LIGHT_RADIUS * scale);

        for (final Layer layer : layers) {
            layer.canvas().setWidth(width);
            layer.canvas().setHeight(height);
            final GraphicsContext gc = layer.canvas().getGraphicsContext2D();
            gc.clearRect(0, 0, width, height);
            layer.painter().paint(gc, width, height);
        }
    }


    private void addStylesheet() {
        final URL stylesheet = MonitorScreen.class.getResource(STYLESHEET);
        if (stylesheet != null) {
            root.getStylesheets().add(stylesheet.toExternalForm());
        }
    }


    private static String now() {
        return LocalTime.now().format(CLOCK_FORMAT);
    }


    /**
     * Something that paints a layer of the screen onto a canvas of the given size.
     */
    @FunctionalInterface
    private interface Painter {
        void paint(GraphicsContext gc, double width, double height);
    }


    /**
     * A canvas drawn over or under the camera feed, and what paints it.
     *
     * @param canvas  the canvas
     * @param painter what paints it at a given size
     */
    private record Layer(Canvas canvas, Painter painter) {
    }


    /**
     * Adds a canvas layer to the screen. It is painted when the scale is first
     * applied, and repainted whenever the scale changes.
     */
    private void addLayer(final Painter painter) {
        final Canvas canvas = new Canvas(SCREEN_WIDTH, SCREEN_HEIGHT);
        canvas.setMouseTransparent(true);
        screen.getChildren().add(canvas);
        layers.add(new Layer(canvas, painter));
    }


    /**
     * Returns how much bigger than the design size a layer is being painted.
     */
    private static double sizeFactor(final double width) {
        return width / SCREEN_WIDTH;
    }


    private static void drawScanlines(final GraphicsContext gc, final double width, final double height) {
        final double factor = sizeFactor(width);
        final double spacing = Math.max(SCANLINE_SPACING, Math.round(SCANLINE_SPACING * factor));
        final double thickness = Math.max(1, Math.round(factor));
        gc.setFill(SCANLINE);
        for (double y = 0; y < height; y += spacing) {
            gc.fillRect(0, y, width, thickness);
        }
    }


    /**
     * Draws faint grey specks, like a weak signal. The pattern is seeded, so
     * it is the same every time.
     */
    private static void drawStatic(final GraphicsContext gc, final double width, final double height) {
        final Random random = new Random(STATIC_SEED);
        final double factor = sizeFactor(width);
        for (int i = 0; i < STATIC_SPECKS; i++) {
            final double grey = random.nextDouble();
            gc.setFill(Color.gray(grey, random.nextDouble() * STATIC_MAX_ALPHA));
            gc.fillRect(random.nextDouble() * width, random.nextDouble() * height, 2 * factor, factor);
        }
    }


    /**
     * Draws shattered glass: jagged cracks running out from an impact point,
     * joined by broken rings near the centre. The pattern is seeded, so the
     * glass breaks the same way every time.
     */
    private static void drawCracks(final GraphicsContext gc, final double width, final double height) {
        final Random random = new Random(CRACK_SEED);
        final double factor = sizeFactor(width);
        final double impactX = width * IMPACT_X;
        final double impactY = height * IMPACT_Y;
        final double reach = Math.hypot(width, height);

        final double[] angles = new double[CRACK_RAYS];
        for (int ray = 0; ray < CRACK_RAYS; ray++) {
            angles[ray] = ray * 2 * Math.PI / CRACK_RAYS + (random.nextDouble() - 0.5) * 0.4;
            final double length = reach * (0.3 + random.nextDouble() * 0.5);
            drawJaggedLine(gc, random, impactX, impactY, angles[ray], length, factor);
        }

        for (final double baseRing : CRACK_RINGS) {
            final double ring = baseRing * factor;
            for (int ray = 0; ray < CRACK_RAYS; ray++) {
                if (random.nextDouble() < 0.35) {
                    continue;
                }
                final double fromRadius = ring * (0.85 + random.nextDouble() * 0.3);
                final double toRadius = ring * (0.85 + random.nextDouble() * 0.3);
                final double next = angles[(ray + 1) % CRACK_RAYS];
                strokeCrack(gc,
                        impactX + fromRadius * Math.cos(angles[ray]), impactY + fromRadius * Math.sin(angles[ray]),
                        impactX + toRadius * Math.cos(next), impactY + toRadius * Math.sin(next), factor, factor);
            }
        }

        final double shatter = SHATTER_RADIUS * factor;
        gc.setFill(SHATTER);
        gc.fillOval(impactX - shatter, impactY - shatter, shatter * 2, shatter * 2);
    }


    private static void drawJaggedLine(final GraphicsContext gc, final Random random, final double startX,
                                       final double startY, final double angle, final double length,
                                       final double factor) {
        double x = startX;
        double y = startY;
        double heading = angle;
        final double step = length / CRACK_SEGMENTS;
        for (int segment = 0; segment < CRACK_SEGMENTS; segment++) {
            heading += (random.nextDouble() - 0.5) * CRACK_WOBBLE;
            final double nextX = x + step * Math.cos(heading);
            final double nextY = y + step * Math.sin(heading);
            final double width = (2.0 * (1 - (double) segment / CRACK_SEGMENTS) + 0.5) * factor;
            strokeCrack(gc, x, y, nextX, nextY, width, factor);
            x = nextX;
            y = nextY;
        }
    }


    private static void strokeCrack(final GraphicsContext gc, final double fromX, final double fromY,
                                    final double toX, final double toY, final double width,
                                    final double shadowOffset) {
        gc.setLineWidth(width);
        gc.setStroke(CRACK_SHADOW);
        gc.strokeLine(fromX + shadowOffset, fromY + shadowOffset, toX + shadowOffset, toY + shadowOffset);
        gc.setStroke(CRACK);
        gc.strokeLine(fromX, fromY, toX, toY);
    }
}