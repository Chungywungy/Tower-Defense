package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A tower the player builds on a tile to deal with the people walking the path.
 *
 * <p>A tower stands at the centre of its tile and acts on a cooldown. Each
 * tick {@code Game} hands every tower the people currently on the map with
 * {@link #setTargets(List)}, and then calls {@link #update(double)}.
 *
 * <p>Towers are aimed by hand: there is no automatic targeting. The
 * player gives a tower an aim point with {@link #setAim(double, double)} and
 * holds its trigger with {@link #setFiring(boolean)}. While the tower is
 * active, aimed and firing, it calls {@link #fire(List)} each time its
 * cooldown passes, which each subclass answers in its own way. A scan tower
 * ignores all of this; {@code Game} makes it scan every tick instead.
 *
 * @author Fawaz
 * @version 2026
 */
public abstract class Tower extends Entity {

    /** The highest level a tower can be upgraded to. */
    public static final int MAX_LEVEL = 3;

    /** How much an upgrade multiplies the range by. */
    private static final double RANGE_GROWTH = 1.1;

    /** How much an upgrade multiplies the fire interval by; smaller means faster. */
    private static final double FIRE_INTERVAL_SHRINK = 0.9;

    private final DeliveryType delivery;
    private final int price;

    private int level;
    private double range;
    private double fireInterval;
    private double timeSinceFire;
    private boolean active;
    private boolean firing;
    private double aimX;
    private double aimY;
    private List<Person> people;


    /**
     * Constructs a level 1 tower at the centre of the given tile.
     *
     * <p>A new tower is active, has no aim point, is not firing, and is ready
     * to fire as soon as it is aimed and its trigger is held.
     *
     * @param tile         the tile the tower stands on; must not be null
     * @param range        how far the tower reaches, in tile units; must be positive and finite
     * @param delivery     how the tower's attacks reach their targets; must not be null
     * @param price        what the tower costs to build; must not be negative
     * @param fireInterval the time between actions, in seconds; must be positive and finite
     * @throws IllegalArgumentException if range or fireInterval is not positive and finite,
     *                                  or price is negative
     * @throws NullPointerException     if tile or delivery is null
     */
    protected Tower(final Tile tile,
                    final double range,
                    final DeliveryType delivery,
                    final int price,
                    final double fireInterval) {
        super(GameMap.centerX(Objects.requireNonNull(tile, "tile must not be null")), GameMap.centerY(tile));
        Objects.requireNonNull(delivery, "delivery must not be null");
        if (!Double.isFinite(range) || range <= 0) {
            throw new IllegalArgumentException("range must be positive and finite, got " + range);
        }
        if (!Double.isFinite(fireInterval) || fireInterval <= 0) {
            throw new IllegalArgumentException("fireInterval must be positive and finite, got " + fireInterval);
        }
        if (price < 0) {
            throw new IllegalArgumentException("price must not be negative, got " + price);
        }
        this.delivery = delivery;
        this.price = price;
        this.range = range;
        this.fireInterval = fireInterval;
        this.timeSinceFire = fireInterval;
        this.level = 1;
        this.active = true;
        this.firing = false;
        this.aimX = Double.NaN;
        this.aimY = Double.NaN;
        this.people = List.of();
    }


    /**
     * Advances this tower's cooldown, and fires if it is active, aimed,
     * firing and ready.
     *
     * <p>The cooldown restarts only when {@link #fire(List)} reports that the
     * tower actually fired, so a tower that could not fire stays ready.
     *
     * @param deltaTime the time since the last update, in seconds; must not be negative
     * @return the entities created by this update, such as shells; empty if
     *         there are none, never null
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    @Override
    public List<Entity> update(final double deltaTime) {
        validateDeltaTime(deltaTime);
        timeSinceFire = Math.min(fireInterval, timeSinceFire + deltaTime);
        if (!active || !firing || !hasAim() || timeSinceFire < fireInterval) {
            return List.of();
        }

        final List<Entity> created = new ArrayList<>();
        if (fire(created)) {
            timeSinceFire = 0;
        }
        return created;
    }


    /**
     * Fires once at this tower's aim point.
     *
     * @param created where to add any entities the shot creates, such as a shell
     * @return true if the tower fired, which restarts its cooldown
     */
    protected abstract boolean fire(List<Entity> created);


    /**
     * Returns which kind of tower this is.
     *
     * @return the tower's type, never null
     */
    public abstract TowerType getType();


    /**
     * Gives this tower the people currently on the map.
     *
     * <p>{@code Game} calls this every tick before updating entities. The
     * tower keeps its own copy of the list.
     *
     * @param people everyone currently on the map; must not be null or contain null
     * @throws NullPointerException if people is null or contains null
     */
    public void setTargets(final List<Person> people) {
        this.people = List.copyOf(Objects.requireNonNull(people, "people must not be null"));
    }


    /**
     * Returns every living person on the path within range.
     *
     * @return the people in range, in the order they were given to the tower, never null
     */
    protected List<Person> getPeopleInRange() {
        return getLivingPeople().stream()
                .filter(this::isInRange)
                .toList();
    }


    /**
     * Returns every person on the map who is alive and still on the path,
     * near or far.
     *
     * @return the living people, in the order they were given to the tower, never null
     */
    protected List<Person> getLivingPeople() {
        return people.stream()
                .filter(person -> !person.isDead() && !person.hasReachedEnd())
                .toList();
    }


    /**
     * Points this tower at a spot on the map. The tower keeps the aim point
     * until it is given another one or {@link #clearAim()} is called.
     *
     * @param x the aim point's x position, in tile units; must be finite
     * @param y the aim point's y position, in tile units; must be finite
     * @throws IllegalArgumentException if x or y is not finite
     */
    public void setAim(final double x, final double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Aim point must be finite, got (" + x + ", " + y + ").");
        }
        this.aimX = x;
        this.aimY = y;
    }


    /**
     * Removes this tower's aim point, so it cannot fire until aimed again.
     */
    public void clearAim() {
        this.aimX = Double.NaN;
        this.aimY = Double.NaN;
    }


    /**
     * Returns whether this tower has an aim point.
     *
     * @return true if the tower has been aimed
     */
    public boolean hasAim() {
        return !Double.isNaN(aimX);
    }


    /**
     * Returns the x position this tower is aimed at.
     *
     * @return the aim point's x position, in tile units, or NaN if the tower has no aim point
     */
    public double getAimX() {
        return aimX;
    }


    /**
     * Returns the y position this tower is aimed at.
     *
     * @return the aim point's y position, in tile units, or NaN if the tower has no aim point
     */
    public double getAimY() {
        return aimY;
    }


    /**
     * Holds or releases this tower's trigger. While it is held, an active,
     * aimed tower fires every time its cooldown passes.
     *
     * @param firing true to hold the trigger, false to release it
     */
    public void setFiring(final boolean firing) {
        this.firing = firing;
    }


    /**
     * Returns whether this tower's trigger is held.
     *
     * @return true if the tower is firing
     */
    public boolean isFiring() {
        return firing;
    }


    /**
     * Allows or forbids this tower to act at all. An inactive tower never
     * fires, even with its trigger held, and an inactive scan tower sees nobody.
     *
     * @param active true to let the tower act, false to hold it
     */
    public void setActive(final boolean active) {
        this.active = active;
    }


    /**
     * Returns whether this tower is allowed to act.
     *
     * @return true if the tower is active
     */
    public boolean isActive() {
        return active;
    }


    /**
     * Returns whether this tower can still be upgraded.
     *
     * @return true if the tower is below {@link #MAX_LEVEL}
     */
    public boolean canUpgrade() {
        return level < MAX_LEVEL;
    }


    /**
     * Upgrades this tower by one level, extending its range and shortening its
     * fire interval. Subclasses override this to improve their own stats too,
     * and should call {@code super.upgrade()} first.
     *
     * @throws IllegalStateException if the tower is already at {@link #MAX_LEVEL}
     */
    public void upgrade() {
        if (!canUpgrade()) {
            throw new IllegalStateException("Tower is already at the maximum level, " + MAX_LEVEL + ".");
        }
        level++;
        range *= RANGE_GROWTH;
        fireInterval *= FIRE_INTERVAL_SHRINK;
        timeSinceFire = Math.min(timeSinceFire, fireInterval);
    }


    /**
     * Returns what it costs to upgrade this tower to its next level.
     *
     * @return the cost of the next upgrade, never negative
     * @throws IllegalStateException if the tower is already at {@link #MAX_LEVEL}
     */
    public int getUpgradePrice() {
        if (!canUpgrade()) {
            throw new IllegalStateException("Tower is already at the maximum level, " + MAX_LEVEL + ".");
        }
        return price * level;
    }


    /**
     * Returns what this tower cost to build.
     *
     * @return the price, never negative
     */
    public int getPrice() {
        return price;
    }


    /**
     * Returns this tower's level.
     *
     * @return the level, from 1 up to {@link #MAX_LEVEL}
     */
    public int getLevel() {
        return level;
    }


    /**
     * Returns how far this tower reaches.
     *
     * @return the range, in tile units, always positive
     */
    public double getRange() {
        return range;
    }


    /**
     * Returns how this tower's attacks reach their targets.
     *
     * @return the delivery type, never null
     */
    public DeliveryType getDelivery() {
        return delivery;
    }


    /**
     * Returns the time this tower waits between actions.
     *
     * @return the fire interval, in seconds, always positive
     */
    public double getFireInterval() {
        return fireInterval;
    }


    /**
     * Returns a String describing this tower.
     *
     * @return a String with this tower's type, level, state, position and aim point
     */
    @Override
    public String toString() {
        return getClass().getSimpleName() + "[level=" + level + ", active=" + active + ", firing=" + firing
                + ", x=" + x + ", y=" + y + ", aimX=" + aimX + ", aimY=" + aimY + "]";
    }


    private boolean isInRange(final Person person) {
        return Math.hypot(person.getX() - x, person.getY() - y) <= range;
    }
}
