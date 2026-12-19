package ca.bcit.comp2522.towerdefence.view;

import ca.bcit.comp2522.towerdefence.controller.ControlGroups;
import ca.bcit.comp2522.towerdefence.controller.ControlGroupsView;
import ca.bcit.comp2522.towerdefence.model.Entity;
import ca.bcit.comp2522.towerdefence.model.Explosion;
import ca.bcit.comp2522.towerdefence.model.GameMap;
import ca.bcit.comp2522.towerdefence.model.GameState;
import ca.bcit.comp2522.towerdefence.model.Person;
import ca.bcit.comp2522.towerdefence.model.PersonType;
import ca.bcit.comp2522.towerdefence.model.Projectile;
import ca.bcit.comp2522.towerdefence.model.Shot;
import ca.bcit.comp2522.towerdefence.model.Tile;
import ca.bcit.comp2522.towerdefence.model.Tower;
import ca.bcit.comp2522.towerdefence.model.TowerType;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the map and everything on it.
 *
 * <p>Positions in the model are in tile units, so the canvas multiplies them
 * by the tile size in pixels. People are drawn in a neutral colour until a
 * scan tower reveals them, so the screen never gives away who is an intruder,
 * and their colour fades back to neutral as their identity fades. Attack
 * towers point their barrels at their aim points; the selected tower's aim
 * point, and every toggled tower's, is marked with a crosshair. A tower in a
 * control group shows its group's key in a badge at its top left, and a
 * toggled tower gets a teal ring. Shells in flight are drawn with a
 * ring where they will land.
 *
 * <p>Shots and explosions are drawn as short-lived effects: a tracer line
 * that fades out, a flash where a shot hit someone, and a ring that grows to
 * an explosion's blast radius. The view passes them in with
 * {@link #addShot(Shot)} and {@link #addExplosion(Explosion)}; they live only
 * here, never in the model.
 *
 * <p>The canvas is resizable: its layout gives it whatever space is free, and
 * it works out the largest whole-pixel tile size that fits the map in that
 * space, centring the map. Because it redraws at its real size rather than
 * being stretched, it stays sharp at any window size. Use
 * {@link #toTileX(double)} and {@link #toTileY(double)} to turn a click on
 * the canvas into tile units.
 *
 * <p>The tower drawings are also available on their own through
 * {@link #drawTowerIcon(GraphicsContext, TowerType, double)}, so the build
 * cards show exactly what the player will place.
 *
 * @author Fawaz
 * @version 2026
 */
public final class MapCanvas extends Canvas {

    private static final Color BACKGROUND = Color.web("#14181b");
    private static final Color BUILDABLE = Color.web("#232b2a");
    private static final Color PATH = Color.web("#4a4f48");
    private static final Color GRID_LINE = Color.web("#2c3533");
    private static final Color PATH_LINE = Color.rgb(95, 217, 168, 0.5);
    private static final Color INACTIVE_SHADE = Color.rgb(0, 0, 0, 0.55);
    private static final Color SELECTION = Color.web("#f2d16b");
    private static final Color TOGGLED = Color.web("#5fd9a8");
    private static final Color GROUP_BADGE = Color.web("#1d2d2a");
    private static final Color RANGE_FILL = Color.rgb(242, 209, 107, 0.08);
    private static final Color UNKNOWN_PERSON = Color.web("#b8b8b8");
    private static final Color ALLY = Color.web("#5fc96b");
    private static final Color INTRUDER = Color.web("#e0524a");
    private static final Color OUTLINE = Color.web("#111111");
    private static final Color SHELL = Color.web("#f0953a");
    private static final Color SHELL_LANDING = Color.rgb(240, 149, 58, 0.45);
    private static final Color AIM = Color.web("#f2d16b");
    private static final Color TRACER = Color.web("#f5f5f5");
    private static final Color HIT_FLASH = Color.web("#fff3c4");
    private static final Color BLAST = Color.web("#f0953a");
    private static final Color LEVEL_TEXT = Color.WHITE;
    private static final Color LEVEL_BADGE = Color.web("#2c2c2a");

    private static final Color TOWER_FRAME = Color.web("#555555");
    private static final Color TOWER_BODY = Color.web("#00aee0");
    private static final Color TOWER_BARREL = Color.web("#999999");
    private static final Color RADAR_SCREEN = Color.web("#0f2f2a");
    private static final Color RADAR_RING = Color.web("#2f7f6a");
    private static final Color RADAR_BEAM = Color.rgb(95, 217, 168, 0.55);
    private static final Color RADAR_BEAM_EDGE = Color.web("#9ff5cf");

    private static final double PERSON_RADIUS = 0.25;
    private static final double SHELL_RADIUS = 0.12;

    /** The aim crosshair's half-width, as a fraction of a tile. */
    private static final double AIM_SIZE = 0.2;
    private static final double[] AIM_DASHES = {2, 4};

    /** How long a tracer stays on screen, in seconds. */
    private static final double TRACER_SECONDS = 0.15;

    /** How long a hit flash stays on screen, in seconds. */
    private static final double HIT_FLASH_SECONDS = 0.2;

    /** How long an explosion ring takes to grow and fade, in seconds. */
    private static final double BLAST_SECONDS = 0.35;

    /** A hit flash's largest radius, as a fraction of a tile. */
    private static final double HIT_FLASH_RADIUS = 0.3;

    /** A tracer's width, as a fraction of a tile. */
    private static final double TRACER_WIDTH = 0.05;
    private static final double SELECTION_WIDTH = 3.0;
    private static final double OUTLINE_WIDTH = 1.5;
    private static final double RING_LINE_WIDTH = 1.5;
    private static final double PATH_LINE_WIDTH = 1.0;
    private static final double[] PATH_DASHES = {4, 6};

    /** The attack tower's body radius, as a fraction of a tile. */
    private static final double BODY_RADIUS = 0.25;

    /** How far the attack tower's barrel reaches from its centre, as a fraction of a tile. */
    private static final double BARREL_LENGTH = 0.45;

    /** The attack tower's barrel width, as a fraction of a tile. */
    private static final double BARREL_WIDTH = 0.18;

    /** The width of the outline around a tower's parts, as a fraction of a tile. */
    private static final double PART_OUTLINE_WIDTH = 0.03;

    /**
     * The direction a new attack tower's barrel points before it has aimed at
     * anyone, in degrees: 0 points right, -90 points straight up.
     */
    private static final double STARTING_BARREL_ANGLE = -70;

    /** The scan tower's radar screen radius, as a fraction of a tile. */
    private static final double RADAR_RADIUS = 0.32;

    /** The radii of the radar's inner rings, as fractions of the screen's radius. */
    private static final double[] RADAR_RINGS = {0.33, 0.66};

    /** How wide the radar's beam is, in degrees. */
    private static final double RADAR_BEAM_WIDTH = 60;

    /** How long the radar's beam takes to go all the way round, in seconds. */
    private static final double RADAR_SWEEP_SECONDS = 2.5;

    /** The beam's direction on a build card's icon, in degrees: up and slightly right. */
    private static final double ICON_BEAM_ANGLE = -80;

    /** The width of the line on the beam's leading edge, as a fraction of a tile. */
    private static final double RADAR_EDGE_WIDTH = 0.035;

    /** The radius of the dot at the radar's centre, as a fraction of a tile. */
    private static final double RADAR_HUB_RADIUS = 0.05;

    /** How far outside a tower's body the selection ring sits, as a fraction of a tile. */
    private static final double SELECTION_RING_GAP = 0.06;

    private static final double LEVEL_FONT_SCALE = 0.2;

    /** How far outside a tower's body the toggled ring sits, as a fraction of a tile. */
    private static final double TOGGLED_RING_GAP = 0.12;
    private static final double TOGGLED_WIDTH = 2.0;

    /** How far right and down of the tower's centre its level badge sits, as a fraction of a tile. */
    private static final double LEVEL_BADGE_OFFSET = 0.3;

    /** The level badge's radius, as a fraction of a tile. */
    private static final double LEVEL_BADGE_RADIUS = 0.13;

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final double FULL_TURN = 360.0;

    private final int columns;
    private final int rows;
    private final double minTileSize;

    private double tileSize;
    private double offsetX;
    private double offsetY;

    /**
     * The direction each attack tower's barrel last pointed, in degrees, so a
     * tower whose aim point is cleared keeps facing the same way instead of
     * snapping back.
     */
    private final Map<Tower, Double> barrelAngles;

    /** The tracers, hit flashes and explosions still on screen, oldest first. */
    private final List<Effect> effects;


    /**
     * A shot or explosion being drawn, and when it started.
     *
     * @param shot       the shot, or null for an explosion
     * @param explosion  the explosion, or null for a shot
     * @param startNanos when the effect started, from {@link System#nanoTime()}
     */
    private record Effect(Shot shot, Explosion explosion, long startNanos) {
    }


    /**
     * Constructs a canvas for a map of the given size.
     *
     * @param columns     the number of tile columns; must be positive
     * @param rows        the number of tile rows; must be positive
     * @param minTileSize the smallest size a tile may be drawn at, in pixels,
     *                    which sets the canvas's minimum and preferred size;
     *                    must be positive
     * @throws IllegalArgumentException if any argument is not positive
     */
    public MapCanvas(final int columns, final int rows, final double minTileSize) {
        super(columns * minTileSize, rows * minTileSize);
        if (columns <= 0 || rows <= 0 || minTileSize <= 0) {
            throw new IllegalArgumentException("Canvas dimensions must be positive.");
        }
        this.columns = columns;
        this.rows = rows;
        this.minTileSize = minTileSize;
        this.barrelAngles = new HashMap<>();
        this.effects = new ArrayList<>();
        updateLayout();
    }


    /**
     * Returns true: the canvas takes whatever size its layout gives it.
     *
     * @return true
     */
    @Override
    public boolean isResizable() {
        return true;
    }


    /**
     * Returns the canvas's minimum width: the map at its smallest tile size.
     *
     * @param height ignored
     * @return the minimum width, in pixels
     */
    @Override
    public double minWidth(final double height) {
        return columns * minTileSize;
    }


    /**
     * Returns the canvas's minimum height: the map at its smallest tile size.
     *
     * @param width ignored
     * @return the minimum height, in pixels
     */
    @Override
    public double minHeight(final double width) {
        return rows * minTileSize;
    }


    /**
     * Returns the canvas's preferred width, the same as its minimum.
     *
     * @param height ignored
     * @return the preferred width, in pixels
     */
    @Override
    public double prefWidth(final double height) {
        return minWidth(height);
    }


    /**
     * Returns the canvas's preferred height, the same as its minimum.
     *
     * @param width ignored
     * @return the preferred height, in pixels
     */
    @Override
    public double prefHeight(final double width) {
        return minHeight(width);
    }


    /**
     * Returns an unlimited maximum width, so the canvas can grow to fill its space.
     *
     * @param height ignored
     * @return {@link Double#MAX_VALUE}
     */
    @Override
    public double maxWidth(final double height) {
        return Double.MAX_VALUE;
    }


    /**
     * Returns an unlimited maximum height, so the canvas can grow to fill its space.
     *
     * @param width ignored
     * @return {@link Double#MAX_VALUE}
     */
    @Override
    public double maxHeight(final double width) {
        return Double.MAX_VALUE;
    }


    /**
     * Resizes the canvas and works out the new tile size.
     *
     * @param width  the new width, in pixels
     * @param height the new height, in pixels
     */
    @Override
    public void resize(final double width, final double height) {
        setWidth(width);
        setHeight(height);
        updateLayout();
    }


    /**
     * Turns a horizontal position on the canvas into tile units.
     *
     * @param canvasX the position, in pixels from the canvas's left edge
     * @return the position in tile units; outside 0 to the map's width if the
     *         point is beside the map
     */
    public double toTileX(final double canvasX) {
        return (canvasX - offsetX) / tileSize;
    }


    /**
     * Turns a vertical position on the canvas into tile units.
     *
     * @param canvasY the position, in pixels from the canvas's top edge
     * @return the position in tile units; outside 0 to the map's height if the
     *         point is above or below the map
     */
    public double toTileY(final double canvasY) {
        return (canvasY - offsetY) / tileSize;
    }


    /**
     * Draws a tower of the given type, centred on a square area of the given
     * size, the way it looks on the map. Used for the build cards.
     *
     * @param gc   where to draw; must not be null
     * @param type the kind of tower to draw; must not be null
     * @param size the width and height of the area, in pixels; the tower is
     *             drawn as if this were one tile
     */
    public static void drawTowerIcon(final GraphicsContext gc, final TowerType type, final double size) {
        final double centre = size / 2;
        if (type == TowerType.ATTACKER) {
            paintAttackTower(gc, centre, centre, size, STARTING_BARREL_ANGLE);
        } else {
            paintRadar(gc, centre, centre, size, ICON_BEAM_ANGLE);
        }
    }


    /**
     * Starts drawing a shot's tracer, and a flash at its end if it hit someone.
     *
     * @param shot the shot; must not be null
     */
    public void addShot(final Shot shot) {
        effects.add(new Effect(shot, null, System.nanoTime()));
    }


    /**
     * Starts drawing an explosion's ring.
     *
     * @param explosion the explosion; must not be null
     */
    public void addExplosion(final Explosion explosion) {
        effects.add(new Effect(null, explosion, System.nanoTime()));
    }


    /**
     * Returns the size one tile is currently drawn at.
     *
     * @return the tile size, in pixels
     */
    public double getTileSize() {
        return tileSize;
    }


    /**
     * Draws the whole game.
     *
     * @param game     the game to draw; must not be null
     * @param selected the tower the player has selected, or null for none
     * @param groups   the player's control groups, or null to draw none
     */
    public void draw(final GameState game, final Tower selected, final ControlGroupsView groups) {
        final GraphicsContext gc = getGraphicsContext2D();
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, getWidth(), getHeight());

        gc.save();
        gc.translate(offsetX, offsetY);
        drawTiles(gc, game.getMap());
        drawPathLine(gc, game.getMap().getPath());
        if (selected != null) {
            drawRange(gc, selected);
        }
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Tower tower) {
                drawTower(gc, tower, tower == selected);
                if (groups != null) {
                    drawGroup(gc, tower, groups);
                }
            }
        }
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Person person) {
                drawPerson(gc, person);
            }
        }
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Projectile projectile) {
                drawProjectile(gc, projectile);
            }
        }
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Tower tower && tower.hasAim()
                    && (tower == selected || groups != null && groups.isToggled(tower))) {
                drawAim(gc, tower);
            }
        }
        drawEffects(gc);
        gc.restore();
    }


    /**
     * Works out the largest whole-pixel tile size that fits the map in the
     * canvas, and the offsets that centre the map.
     */
    private void updateLayout() {
        tileSize = Math.max(1, Math.floor(Math.min(getWidth() / columns, getHeight() / rows)));
        offsetX = Math.floor((getWidth() - columns * tileSize) / 2);
        offsetY = Math.floor((getHeight() - rows * tileSize) / 2);
    }


    private void drawTiles(final GraphicsContext gc, final GameMap map) {
        gc.setStroke(GRID_LINE);
        gc.setLineWidth(1);
        for (int row = 0; row < map.getHeight(); row++) {
            for (int col = 0; col < map.getWidth(); col++) {
                final Tile tile = map.getTile(col, row);
                gc.setFill(tile.isBuildable() ? BUILDABLE : PATH);
                gc.fillRect(col * tileSize, row * tileSize, tileSize, tileSize);
                gc.strokeRect(col * tileSize, row * tileSize, tileSize, tileSize);
            }
        }
    }


    /**
     * Draws a thin dashed line along the middle of the path, so it reads as a
     * monitored route.
     */
    private void drawPathLine(final GraphicsContext gc, final List<Tile> path) {
        final double[] xs = new double[path.size()];
        final double[] ys = new double[path.size()];
        for (int i = 0; i < path.size(); i++) {
            xs[i] = GameMap.centerX(path.get(i)) * tileSize;
            ys[i] = GameMap.centerY(path.get(i)) * tileSize;
        }
        gc.setStroke(PATH_LINE);
        gc.setLineWidth(PATH_LINE_WIDTH);
        gc.setLineDashes(PATH_DASHES);
        gc.strokePolyline(xs, ys, path.size());
        gc.setLineDashes(null);
    }


    private void drawRange(final GraphicsContext gc, final Tower tower) {
        final double radius = tower.getRange() * tileSize;
        final double cx = tower.getX() * tileSize;
        final double cy = tower.getY() * tileSize;
        gc.setFill(RANGE_FILL);
        gc.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        gc.setStroke(SELECTION);
        gc.setLineWidth(1);
        gc.strokeOval(cx - radius, cy - radius, radius * 2, radius * 2);
    }


    private void drawTower(final GraphicsContext gc, final Tower tower, final boolean isSelected) {
        final double centreX = tower.getX() * tileSize;
        final double centreY = tower.getY() * tileSize;
        final double radius;
        if (tower.getType() == TowerType.ATTACKER) {
            paintAttackTower(gc, centreX, centreY, tileSize, barrelAngle(tower));
            radius = tileSize * BODY_RADIUS;
        } else {
            paintRadar(gc, centreX, centreY, tileSize, tower.isActive() ? sweepAngle() : Double.NaN);
            radius = tileSize * RADAR_RADIUS;
        }

        if (!tower.isActive()) {
            gc.setFill(INACTIVE_SHADE);
            gc.fillOval(centreX - radius, centreY - radius, radius * 2, radius * 2);
        }

        if (isSelected) {
            final double ring = radius + tileSize * SELECTION_RING_GAP;
            gc.setStroke(SELECTION);
            gc.setLineWidth(SELECTION_WIDTH);
            gc.strokeOval(centreX - ring, centreY - ring, ring * 2, ring * 2);
        }

        drawLevelBadge(gc, tower);
    }


    /**
     * Draws an attack tower: a grey barrel pointing in the given direction,
     * under a round blue body.
     */
    private static void paintAttackTower(final GraphicsContext gc, final double centreX, final double centreY,
                                         final double tile, final double angle) {
        gc.setStroke(TOWER_FRAME);
        gc.setLineWidth(tile * PART_OUTLINE_WIDTH);

        gc.save();
        gc.translate(centreX, centreY);
        gc.rotate(angle);
        final double barrelWidth = tile * BARREL_WIDTH;
        gc.setFill(TOWER_BARREL);
        gc.fillRect(0, -barrelWidth / 2, tile * BARREL_LENGTH, barrelWidth);
        gc.strokeRect(0, -barrelWidth / 2, tile * BARREL_LENGTH, barrelWidth);
        gc.restore();

        final double radius = tile * BODY_RADIUS;
        gc.setFill(TOWER_BODY);
        gc.fillOval(centreX - radius, centreY - radius, radius * 2, radius * 2);
        gc.strokeOval(centreX - radius, centreY - radius, radius * 2, radius * 2);
    }


    /**
     * Draws a scan tower: a round radar screen with rings and, unless the
     * beam angle is NaN, a beam pointing in the given direction.
     */
    private static void paintRadar(final GraphicsContext gc, final double centreX, final double centreY,
                                   final double tile, final double beamAngle) {
        final double radius = tile * RADAR_RADIUS;

        gc.setFill(RADAR_SCREEN);
        gc.fillOval(centreX - radius, centreY - radius, radius * 2, radius * 2);

        gc.setStroke(RADAR_RING);
        gc.setLineWidth(RING_LINE_WIDTH);
        for (final double ring : RADAR_RINGS) {
            final double ringRadius = radius * ring;
            gc.strokeOval(centreX - ringRadius, centreY - ringRadius, ringRadius * 2, ringRadius * 2);
        }

        if (!Double.isNaN(beamAngle)) {
            gc.setFill(RADAR_BEAM);
            gc.fillArc(centreX - radius, centreY - radius, radius * 2, radius * 2,
                    -beamAngle, RADAR_BEAM_WIDTH, ArcType.ROUND);

            final double radians = Math.toRadians(beamAngle);
            gc.setStroke(RADAR_BEAM_EDGE);
            gc.setLineWidth(tile * RADAR_EDGE_WIDTH);
            gc.strokeLine(centreX, centreY,
                    centreX + radius * Math.cos(radians), centreY + radius * Math.sin(radians));
        }

        final double hub = tile * RADAR_HUB_RADIUS;
        gc.setFill(RADAR_BEAM_EDGE);
        gc.fillOval(centreX - hub, centreY - hub, hub * 2, hub * 2);

        gc.setStroke(TOWER_FRAME);
        gc.setLineWidth(tile * PART_OUTLINE_WIDTH);
        gc.strokeOval(centreX - radius, centreY - radius, radius * 2, radius * 2);
    }


    /**
     * Returns the direction to draw a tower's barrel, turning it toward the
     * tower's aim point if it has one.
     */
    private double barrelAngle(final Tower tower) {
        if (tower.hasAim() && (tower.getAimX() != tower.getX() || tower.getAimY() != tower.getY())) {
            final double angle = Math.toDegrees(Math.atan2(
                    tower.getAimY() - tower.getY(), tower.getAimX() - tower.getX()));
            barrelAngles.put(tower, angle);
        }
        return barrelAngles.getOrDefault(tower, STARTING_BARREL_ANGLE);
    }


    /**
     * Returns the radar beam's current direction. It comes from the clock, so
     * every scan tower sweeps in step.
     */
    private static double sweepAngle() {
        final double seconds = System.nanoTime() / NANOS_PER_SECOND;
        return (seconds / RADAR_SWEEP_SECONDS * FULL_TURN) % FULL_TURN;
    }


    /**
     * Draws the tower's level in a small badge at the bottom right of its
     * tile, where it doesn't cover the tower itself.
     */
    private void drawLevelBadge(final GraphicsContext gc, final Tower tower) {
        final double badgeX = (tower.getX() + LEVEL_BADGE_OFFSET) * tileSize;
        final double badgeY = (tower.getY() + LEVEL_BADGE_OFFSET) * tileSize;
        final double radius = tileSize * LEVEL_BADGE_RADIUS;

        gc.setFill(LEVEL_BADGE);
        gc.fillOval(badgeX - radius, badgeY - radius, radius * 2, radius * 2);
        gc.setStroke(TOWER_FRAME);
        gc.setLineWidth(OUTLINE_WIDTH);
        gc.strokeOval(badgeX - radius, badgeY - radius, radius * 2, radius * 2);

        gc.setFill(LEVEL_TEXT);
        gc.setFont(Font.font(tileSize * LEVEL_FONT_SCALE));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText(String.valueOf(tower.getLevel()), badgeX, badgeY);
    }


    /**
     * Draws a person in a colour blended from neutral toward their type's
     * colour by how sure the player is of their identity, so a revealed
     * person fades back to neutral once no scanner can see them.
     */
    private void drawPerson(final GraphicsContext gc, final Person person) {
        final Color typeColour = person.getType() == PersonType.ALLY ? ALLY : INTRUDER;
        final Color colour = UNKNOWN_PERSON.interpolate(typeColour, person.getIdentityConfidence());
        final double radius = PERSON_RADIUS * tileSize;
        final double cx = person.getX() * tileSize;
        final double cy = person.getY() * tileSize;
        gc.setFill(colour);
        gc.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        gc.setStroke(OUTLINE);
        gc.setLineWidth(OUTLINE_WIDTH);
        gc.strokeOval(cx - radius, cy - radius, radius * 2, radius * 2);
    }


    /**
     * Draws a shell in flight, and a faint ring showing how far its
     * explosion will reach where it lands.
     */
    private void drawProjectile(final GraphicsContext gc, final Projectile shell) {
        final double blast = shell.getBlastRadius() * tileSize;
        gc.setStroke(SHELL_LANDING);
        gc.setLineWidth(1);
        gc.strokeOval(shell.getTargetX() * tileSize - blast, shell.getTargetY() * tileSize - blast,
                blast * 2, blast * 2);

        final double radius = SHELL_RADIUS * tileSize;
        gc.setFill(SHELL);
        gc.fillOval(shell.getX() * tileSize - radius, shell.getY() * tileSize - radius,
                radius * 2, radius * 2);
    }


    /**
     * Marks a tower's control group: a teal ring while it is toggled, and its
     * group's key in a badge at the top left of its tile.
     */
    private void drawGroup(final GraphicsContext gc, final Tower tower, final ControlGroupsView groups) {
        final double centreX = tower.getX() * tileSize;
        final double centreY = tower.getY() * tileSize;
        if (groups.isToggled(tower)) {
            final double ring = tileSize * (BODY_RADIUS + TOGGLED_RING_GAP);
            gc.setStroke(TOGGLED);
            gc.setLineWidth(TOGGLED_WIDTH);
            gc.strokeOval(centreX - ring, centreY - ring, ring * 2, ring * 2);
        }

        final int group = groups.groupOf(tower);
        if (group == ControlGroups.NO_GROUP) {
            return;
        }
        final double badgeX = (tower.getX() - LEVEL_BADGE_OFFSET) * tileSize;
        final double badgeY = (tower.getY() - LEVEL_BADGE_OFFSET) * tileSize;
        final double radius = tileSize * LEVEL_BADGE_RADIUS;
        gc.setFill(GROUP_BADGE);
        gc.fillOval(badgeX - radius, badgeY - radius, radius * 2, radius * 2);
        gc.setStroke(TOGGLED);
        gc.setLineWidth(OUTLINE_WIDTH);
        gc.strokeOval(badgeX - radius, badgeY - radius, radius * 2, radius * 2);
        gc.setFill(LEVEL_TEXT);
        gc.setFont(Font.font(tileSize * LEVEL_FONT_SCALE));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText(ControlGroups.keyName(group), badgeX, badgeY);
    }


    /**
     * Draws a dashed line from a tower to its aim point and a crosshair on the point.
     */
    private void drawAim(final GraphicsContext gc, final Tower tower) {
        final double ax = tower.getAimX() * tileSize;
        final double ay = tower.getAimY() * tileSize;
        final double size = AIM_SIZE * tileSize;
        gc.setStroke(AIM);
        gc.setLineWidth(1);
        gc.setLineDashes(AIM_DASHES);
        gc.strokeLine(tower.getX() * tileSize, tower.getY() * tileSize, ax, ay);
        gc.setLineDashes(null);
        gc.setLineWidth(2);
        gc.strokeLine(ax - size, ay, ax + size, ay);
        gc.strokeLine(ax, ay - size, ax, ay + size);
        gc.strokeOval(ax - size * 0.6, ay - size * 0.6, size * 1.2, size * 1.2);
    }


    /**
     * Draws every tracer, hit flash and explosion still on screen, fading
     * each by its age, and forgets the ones that have finished.
     */
    private void drawEffects(final GraphicsContext gc) {
        final long now = System.nanoTime();
        effects.removeIf(effect -> ageOf(effect, now) > lifetimeOf(effect));
        gc.save();
        for (final Effect effect : effects) {
            if (effect.shot() != null) {
                drawShot(gc, effect.shot(), ageOf(effect, now));
            } else {
                drawBlast(gc, effect.explosion(), ageOf(effect, now) / BLAST_SECONDS);
            }
        }
        gc.restore();
    }


    private static double ageOf(final Effect effect, final long now) {
        return (now - effect.startNanos()) / NANOS_PER_SECOND;
    }


    private static double lifetimeOf(final Effect effect) {
        if (effect.shot() == null) {
            return BLAST_SECONDS;
        }
        return effect.shot().hit() ? Math.max(TRACER_SECONDS, HIT_FLASH_SECONDS) : TRACER_SECONDS;
    }


    /**
     * Draws a tracer that fades out, and, if the shot hit someone, a flash at
     * its end that shrinks away.
     */
    private void drawShot(final GraphicsContext gc, final Shot shot, final double age) {
        if (age <= TRACER_SECONDS) {
            gc.setGlobalAlpha(1 - age / TRACER_SECONDS);
            gc.setStroke(TRACER);
            gc.setLineWidth(Math.max(1, TRACER_WIDTH * tileSize));
            gc.strokeLine(shot.fromX() * tileSize, shot.fromY() * tileSize,
                    shot.toX() * tileSize, shot.toY() * tileSize);
        }
        if (shot.hit() && age <= HIT_FLASH_SECONDS) {
            final double fade = 1 - age / HIT_FLASH_SECONDS;
            final double radius = HIT_FLASH_RADIUS * tileSize * fade;
            gc.setGlobalAlpha(fade);
            gc.setFill(HIT_FLASH);
            gc.fillOval(shot.toX() * tileSize - radius, shot.toY() * tileSize - radius, radius * 2, radius * 2);
        }
        gc.setGlobalAlpha(1);
    }


    /**
     * Draws an explosion as a filled ring that grows to the blast radius and fades out.
     */
    private void drawBlast(final GraphicsContext gc, final Explosion explosion, final double progress) {
        final double radius = explosion.radius() * tileSize * Math.min(1, 0.4 + progress);
        final double cx = explosion.x() * tileSize;
        final double cy = explosion.y() * tileSize;
        gc.setGlobalAlpha((1 - progress) * 0.35);
        gc.setFill(BLAST);
        gc.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        gc.setGlobalAlpha(1 - progress);
        gc.setStroke(BLAST);
        gc.setLineWidth(2);
        gc.strokeOval(cx - radius, cy - radius, radius * 2, radius * 2);
        gc.setGlobalAlpha(1);
    }
}
