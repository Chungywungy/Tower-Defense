package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A tower that shoots at the spot the player aims it at.
 *
 * <p>A {@link DeliveryType#PRECISION} tower fires hitscan shots: each
 * shot travels instantly along the line from the tower toward its aim point,
 * as far as the tower's range, and hits the first living person on that
 * line, ally or intruder. A person counts as on the line if their centre is
 * within {@value #HIT_RADIUS} tiles of it.
 *
 * <p>An {@link DeliveryType#AREA} tower fires a visible shell that flies
 * to the aim point, or as far toward it as the tower's range allows, and
 * explodes there, hitting everyone within its blast radius, allies included.
 *
 * <p>Every hit removes the tower's damage and may also change the person's speed.
 * Each precision shot is also recorded as a {@link Shot}, which {@code Game}
 * collects with {@link #takeShots()} and passes on to the view.
 *
 * @author Fawaz
 * @author Jake
 * @version 2026
 */
public final class AttackTower extends Tower {

    private static final double DEFAULT_RANGE = 2.5;
    private static final int DEFAULT_PRICE = 50;
    private static final double DEFAULT_FIRE_INTERVAL = 1.0;
    private static final int DEFAULT_DAMAGE = 5;

    /** How much damage each upgrade adds. */
    private static final int DAMAGE_PER_UPGRADE = 2;

    /** How close to a precision shot's line a person's centre must be to be hit, in tile units. */
    public static final double HIT_RADIUS = 0.3;

    /** How fast an area tower's shells fly, in tiles per second. */
    public static final double SHELL_SPEED = 6.0;

    /** How far an area hit reaches, in tile units. Ignored by precision towers. */
    private static final double BLAST_RADIUS = 1.0;

    private int damage;
    private final Speed speedEffect;
    private final List<Shot> shots = new ArrayList<>();


    /**
     * Constructs an attack tower with the default stats on the given tile.
     *
     * @param tile the tile the tower stands on; must not be null
     * @throws NullPointerException if tile is null
     */
    public AttackTower(final Tile tile) {
        this(tile, DEFAULT_RANGE, DeliveryType.PRECISION, DEFAULT_PRICE, DEFAULT_FIRE_INTERVAL,
                DEFAULT_DAMAGE, null);
    }


    /**
     * Constructs an attack tower with the given stats.
     *
     * @param tile         the tile the tower stands on; must not be null
     * @param range        how far the tower reaches, in tile units; must be positive and finite
     * @param delivery     how the tower's attacks reach their targets; must not be null
     * @param price        what the tower costs to build; must not be negative
     * @param fireInterval the time between shots, in seconds; must be positive and finite
     * @param damage       the hit points each shot removes; must not be negative
     *                     (zero is allowed, for a tower whose shots only slow)
     * @param speedEffect  the speed each hit gives its target, or null for no effect
     * @throws IllegalArgumentException if range or fireInterval is not positive and finite,
     *                                  or price or damage is negative
     * @throws NullPointerException     if tile or delivery is null
     */
    public AttackTower(final Tile tile,
                       final double range,
                       final DeliveryType delivery,
                       final int price,
                       final double fireInterval,
                       final int damage,
                       final Speed speedEffect) {
        super(tile, range, delivery, price, fireInterval);
        if (damage < 0) {
            throw new IllegalArgumentException("damage must not be negative, got " + damage);
        }
        this.damage = damage;
        this.speedEffect = speedEffect;
    }


    /**
     * Fires one shot at the aim point: a hitscan hit for a precision tower, or
     * a shell for an area tower.
     *
     * @param created where the shell goes, for an area tower
     * @return true if the tower fired; false only if the aim point is exactly
     *         on the tower, which gives the shot no direction
     */
    @Override
    protected boolean fire(final List<Entity> created) {
        final double dx = getAimX() - x;
        final double dy = getAimY() - y;
        final double distance = Math.hypot(dx, dy);
        if (distance == 0) {
            return false;
        }
        final double dirX = dx / distance;
        final double dirY = dy / distance;

        if (getDelivery() == DeliveryType.AREA) {
            final double reach = Math.min(distance, getRange());
            created.add(new Projectile(x, y, x + dirX * reach, y + dirY * reach, SHELL_SPEED,
                    damage, BLAST_RADIUS, speedEffect));
        } else {
            final Person hit = firstPersonOnLine(dirX, dirY);
            final double length;
            if (hit == null) {
                length = getRange();
            } else {
                length = (hit.getX() - x) * dirX + (hit.getY() - y) * dirY;
                hit.takeDamage(damage);
                if (speedEffect != null && !hit.isDead()) {
                    hit.setSpeed(speedEffect);
                }
            }
            shots.add(new Shot(x, y, x + dirX * length, y + dirY * length, hit != null));
        }
        return true;
    }


    /**
     * Returns the precision shots fired since the last call, and forgets them.
     *
     * @return the shots, oldest first; empty if there are none, never null
     */
    public List<Shot> takeShots() {
        final List<Shot> taken = List.copyOf(shots);
        shots.clear();
        return taken;
    }


    /**
     * Returns the living person nearest the tower whose centre is within
     * {@link #HIT_RADIUS} of the line from the tower in the given direction,
     * up to the tower's range.
     */
    private Person firstPersonOnLine(final double dirX, final double dirY) {
        Person first = null;
        double firstAlong = Double.POSITIVE_INFINITY;
        for (final Person person : getLivingPeople()) {
            final double px = person.getX() - x;
            final double py = person.getY() - y;
            final double along = px * dirX + py * dirY;
            final double across = Math.abs(px * dirY - py * dirX);
            if (along >= 0 && along <= getRange() && across <= HIT_RADIUS && along < firstAlong) {
                first = person;
                firstAlong = along;
            }
        }
        return first;
    }


    /**
     * Upgrades this tower by one level, which also increases the damage of its shots.
     *
     * @throws IllegalStateException if the tower is already at its maximum level
     */
    @Override
    public void upgrade() {
        super.upgrade();
        damage += DAMAGE_PER_UPGRADE;
    }


    /**
     * Returns {@link TowerType#ATTACKER}.
     *
     * @return the attacker tower type
     */
    @Override
    public TowerType getType() {
        return TowerType.ATTACKER;
    }


    /**
     * Returns the hit points each of this tower's shots removes.
     *
     * @return the damage, never negative
     */
    public int getDamage() {
        return damage;
    }


    /**
     * Returns the speed each hit gives its target.
     *
     * @return the speed effect, or null if this tower's shots do not change speed
     */
    public Speed getSpeedEffect() {
        return speedEffect;
    }
}