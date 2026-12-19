package ca.bcit.comp2522.towerdefence.model;

import java.util.List;
import java.util.Objects;

/**
 * A tower that reveals whether the people near it are allies or intruders.
 *
 * <p>A scan tower never fires projectiles. {@code Game} calls
 * {@link #scan(List)} once every tick, before any tower acts, and the scan
 * tower marks everyone within its range as seen. A person's identity stays
 * certain for {@value Person#IDENTITY_HOLD_SECONDS} s after they leave range
 * and then fades over the scanner's fade time (see
 * {@link Person#getIdentityConfidence()}), so intruders must be shot while
 * they are near a scanner or soon after. Upgrading a scan tower lengthens its
 * fade time as well as its range.
 *
 * <p>Because it does not shoot, a scan tower ignores its aim point, its
 * trigger and its cooldown. An inactive scan tower sees nobody.
 *
 * @author Fawaz
 * @author Jake
 * @version 2026
 */
public final class ScanTower extends Tower {

    /** How long a scan tower's sightings take to fade at level 1, in seconds. */
    public static final double DEFAULT_FADE_SECONDS = Person.DEFAULT_FADE_SECONDS;

    /** How much each upgrade lengthens the fade time, in seconds. */
    public static final double FADE_PER_UPGRADE = 1.0;

    private static final double DEFAULT_RANGE = 3.0;
    private static final int DEFAULT_PRICE = 40;
    private static final double DEFAULT_FIRE_INTERVAL = 1.0;

    private double fadeSeconds;


    /**
     * Constructs a scan tower with the default stats on the given tile.
     *
     * @param tile the tile the tower stands on; must not be null
     * @throws NullPointerException if tile is null
     */
    public ScanTower(final Tile tile) {
        this(tile, DEFAULT_RANGE, DEFAULT_PRICE, DEFAULT_FIRE_INTERVAL);
    }


    /**
     * Constructs a scan tower with the given stats and the default fade time.
     *
     * @param tile         the tile the tower stands on; must not be null
     * @param range        how far the tower reaches, in tile units; must be positive and finite
     * @param price        what the tower costs to build; must not be negative
     * @param fireInterval the tower's cooldown, in seconds; must be positive and finite.
     *                     Scanning does not use it.
     * @throws IllegalArgumentException if range or fireInterval is not positive and finite,
     *                                  or price is negative
     * @throws NullPointerException     if tile is null
     */
    public ScanTower(final Tile tile, final double range, final int price, final double fireInterval) {
        super(tile, range, DeliveryType.AREA, price, fireInterval);
        this.fadeSeconds = DEFAULT_FADE_SECONDS;
    }


    /**
     * Marks every living person within range as seen, with this tower's fade
     * time. Does nothing while the tower is inactive.
     *
     * <p>When several scan towers see the same person in one tick, the last
     * one to scan sets the fade time.
     *
     * @param people everyone currently on the map; must not be null
     * @throws NullPointerException if people is null
     */
    public void scan(final List<Person> people) {
        setTargets(Objects.requireNonNull(people, "people must not be null"));
        if (!isActive()) {
            return;
        }
        getPeopleInRange().forEach(person -> person.see(fadeSeconds));
    }


    /**
     * Does nothing; scan towers reveal people through {@link #scan(List)}.
     *
     * @param created not used, since scan towers never create entities
     * @return false, since scan towers never fire
     */
    @Override
    protected boolean fire(final List<Entity> created) {
        return false;
    }


    /**
     * Upgrades this tower by one level, which also lengthens its fade time
     * by {@value #FADE_PER_UPGRADE} s.
     *
     * @throws IllegalStateException if the tower is already at its maximum level
     */
    @Override
    public void upgrade() {
        super.upgrade();
        fadeSeconds += FADE_PER_UPGRADE;
    }


    /**
     * Returns how long this tower's sightings take to fade once the hold is over.
     *
     * @return the fade time, in seconds; always positive
     */
    public double getFadeSeconds() {
        return fadeSeconds;
    }


    /**
     * Returns {@link TowerType#SCANNER}.
     *
     * @return the scanner tower type
     */
    @Override
    public TowerType getType() {
        return TowerType.SCANNER;
    }
}
