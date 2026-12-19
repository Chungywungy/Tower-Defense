package ca.bcit.comp2522.towerdefence.model;

import java.util.List;
import java.util.Objects;

/**
 * An ally or intruder walking along the map's path.
 *
 * <p>A person spawns at the centre of the first path tile and walks from
 * tile centre to tile centre until it reaches the last one. Allies and
 * intruders behave the same way; only their {@link PersonType} differs, and
 * the player cannot tell them apart until a scan tower reveals them.
 *
 * <p>How sure the player is of a person's identity is kept as a confidence
 * from 0 to 1 (see {@link #getIdentityConfidence()}). It is 1 while a scan
 * tower can see the person and for {@value #IDENTITY_HOLD_SECONDS} s after,
 * then falls to 0 over the fade time of the last scanner that saw them. The
 * view turns the confidence into colour; the model never deals in colour.
 *
 * <p>A person that has died or reached the end of the path stops moving.
 * {@code Game} checks {@link #isDead()} and {@link #hasReachedEnd()} after
 * its update loop and removes the person then.
 *
 * @author Fawaz
 * @version 2026
 */
public class Person extends Entity {

    /** How long a person's identity stays certain after a scanner last saw them, in seconds. */
    public static final double IDENTITY_HOLD_SECONDS = 1.0;

    /** The fade time used by {@link #setReveal(boolean)}, in seconds. */
    public static final double DEFAULT_FADE_SECONDS = 3.0;

    private static final double NEVER_SEEN = Double.POSITIVE_INFINITY;

    /** The path tile this person is walking toward; the end tile once it has arrived. */
    protected Tile targetTile;

    private final PersonType type;
    private final GameMap map;
    private int hp;
    private Speed speed;
    private double secondsUnseen;
    private double fadeSeconds;
    private boolean dead;
    private boolean reachedEnd;


    /**
     * Constructs a person standing at the centre of the map's start tile.
     *
     * @param type  whether this person is an ally or an intruder; must not be null
     * @param hp    the starting hit points; must be positive
     * @param speed how fast this person walks; must not be null
     * @param map   the map whose path this person walks; must not be null
     * @throws IllegalArgumentException if hp is not positive
     * @throws NullPointerException     if type, speed or map is null
     */
    public Person(final PersonType type, final int hp, final Speed speed, final GameMap map) {
        super(GameMap.centerX(startTileOf(map)), GameMap.centerY(startTileOf(map)));
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(speed, "speed must not be null");
        if (hp <= 0) {
            throw new IllegalArgumentException("hp must be positive, got " + hp);
        }
        this.type = type;
        this.hp = hp;
        this.speed = speed;
        this.map = map;
        this.secondsUnseen = NEVER_SEEN;
        this.fadeSeconds = DEFAULT_FADE_SECONDS;
        this.dead = false;

        final Tile start = map.getStartTile();
        final Tile next = map.getNextTile(start);
        if (next == null) {
            this.targetTile = start;
            this.reachedEnd = true;
        } else {
            this.targetTile = next;
            this.reachedEnd = false;
        }
    }


    /**
     * Walks this person along the path.
     *
     * <p>The person covers {@code speed × deltaTime} tiles. If that is enough
     * to reach the target tile's centre, the leftover distance is carried on
     * toward the next tile, so a large time step never cuts a corner or loses
     * distance. A person that is dead or has reached the end does not move.
     * The time also counts toward fading this person's identity.
     *
     * @param deltaTime the time since the last update, in seconds; must not be negative
     * @return an empty list, since people never create new entities
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    @Override
    public List<Entity> update(final double deltaTime) {
        validateDeltaTime(deltaTime);
        secondsUnseen += deltaTime;
        if (dead || reachedEnd) {
            return List.of();
        }

        double remaining = speed.getTilesPerSecond() * deltaTime;
        while (remaining > 0 && !reachedEnd) {
            final double dx = GameMap.centerX(targetTile) - x;
            final double dy = GameMap.centerY(targetTile) - y;
            final double distance = Math.hypot(dx, dy);

            if (distance <= remaining) {
                x = GameMap.centerX(targetTile);
                y = GameMap.centerY(targetTile);
                remaining -= distance;
                advanceTarget();
            } else {
                x += dx / distance * remaining;
                y += dy / distance * remaining;
                remaining = 0;
            }
        }
        return List.of();
    }


    /**
     * Reduces this person's hit points. If they drop to zero or below, the
     * person dies. Damage to a person who is already dead is ignored.
     *
     * @param damage the hit points to remove; must not be negative
     * @throws IllegalArgumentException if damage is negative
     */
    public void takeDamage(final int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("damage must not be negative, got " + damage);
        }
        if (dead) {
            return;
        }
        hp = Math.max(0, hp - damage);
        if (hp == 0) {
            die();
        }
    }


    /**
     * Changes how fast this person walks, for example when a projectile slows them.
     *
     * @param speed the new speed; must not be null
     * @throws NullPointerException if speed is null
     */
    public void setSpeed(final Speed speed) {
        this.speed = Objects.requireNonNull(speed, "speed must not be null");
    }


    /**
     * Records that a scan tower can see this person right now: their identity
     * becomes certain, and later fades over the given time.
     *
     * @param fade how long the identity takes to fade once the hold is over,
     *             in seconds; must be positive and finite
     * @throws IllegalArgumentException if fade is not positive and finite
     */
    public void see(final double fade) {
        if (!Double.isFinite(fade) || fade <= 0) {
            throw new IllegalArgumentException("fade must be positive and finite, got " + fade);
        }
        this.secondsUnseen = 0;
        this.fadeSeconds = fade;
    }


    /**
     * Sets whether the player can see this person's type. Revealing someone is
     * the same as a scanner seeing them with the default fade time; hiding them
     * makes them unknown again at once.
     *
     * @param revealed true to show this person as an ally or intruder
     */
    public void setReveal(final boolean revealed) {
        if (revealed) {
            see(DEFAULT_FADE_SECONDS);
        } else {
            secondsUnseen = NEVER_SEEN;
        }
    }


    /**
     * Returns how sure the player is of this person's identity.
     *
     * @return 1 while a scanner sees them and for the hold time after, then
     *         falling steadily to 0 over the fade time; 0 if never seen
     */
    public double getIdentityConfidence() {
        if (secondsUnseen <= IDENTITY_HOLD_SECONDS) {
            return 1.0;
        }
        return Math.max(0.0, 1.0 - (secondsUnseen - IDENTITY_HOLD_SECONDS) / fadeSeconds);
    }


    /**
     * Returns whether the player can tell what this person is at all.
     *
     * @return true if the identity confidence is above 0
     */
    public boolean isRevealed() {
        return getIdentityConfidence() > 0;
    }


    /**
     * Returns whether this person has been killed.
     *
     * @return true if this person's hit points reached zero
     */
    public boolean isDead() {
        return dead;
    }


    /**
     * Returns whether this person has walked to the end of the path.
     *
     * @return true if this person is standing on the centre of the end tile
     */
    public boolean hasReachedEnd() {
        return reachedEnd;
    }


    /**
     * Returns whether this person is an ally or an intruder.
     *
     * @return the person's type, never null
     */
    public PersonType getType() {
        return type;
    }


    /**
     * Returns this person's remaining hit points.
     *
     * @return the hit points, zero once dead
     */
    public int getHp() {
        return hp;
    }


    /**
     * Returns how fast this person currently walks.
     *
     * @return the current speed, never null
     */
    public Speed getSpeed() {
        return speed;
    }


    /**
     * Returns the path tile this person is walking toward.
     *
     * @return the target tile; the end tile once this person has arrived
     */
    public Tile getTargetTile() {
        return targetTile;
    }


    /**
     * Returns a String describing this person.
     *
     * @return a String with this person's type, hp, position and state
     */
    @Override
    public String toString() {
        return "Person[type=" + type + ", hp=" + hp + ", speed=" + speed + ", x=" + x + ", y=" + y
                + ", revealed=" + isRevealed() + ", dead=" + dead + ", reachedEnd=" + reachedEnd + "]";
    }


    private void advanceTarget() {
        final Tile next = map.getNextTile(targetTile);
        if (next == null) {
            reachedEnd = true;
        } else {
            targetTile = next;
        }
    }


    private void die() {
        dead = true;
    }


    private static Tile startTileOf(final GameMap map) {
        return Objects.requireNonNull(map, "map must not be null").getStartTile();
    }
}
