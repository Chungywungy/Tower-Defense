package ca.bcit.comp2522.towerdefence.model;

import java.util.List;
import java.util.Objects;

/**
 * A shell fired by an area attack tower, flying to a spot and exploding there.
 *
 * <p>A shell flies in a straight line from where it was fired to its target
 * point at its own speed, in tiles per second. It arrives when the point is
 * within the distance it can travel this tick, so a large time step never
 * lets it fly past. On arrival it explodes and is done.
 *
 * <p>The explosion hits every living person within the blast radius of the
 * target point, allies and intruders alike. For the shell to find those
 * people, {@code Game} gives it the current people each tick with
 * {@link #setPeople(List)}. Everyone hit loses the shell's damage and, if the
 * shell has a speed effect and they survived, has their speed changed to it.
 * {@code Game} checks {@link #isDone()} after its update loop and removes
 * finished shells then.
 *
 * <p>Precision towers do not use projectiles: their shots are hitscan.
 *
 * @author Fawaz
 * @author Jake
 * @version 2026
 */
public final class Projectile extends Entity {

    private final double targetX;
    private final double targetY;
    private final double speed;
    private final int damage;
    private final double blastRadius;
    private final Speed speedEffect;

    private List<Person> people;
    private boolean done;


    /**
     * Constructs a shell at the given position, flying toward a target point.
     *
     * @param x           the starting x position, in tile units; must be finite
     * @param y           the starting y position, in tile units; must be finite
     * @param targetX     the x position the shell explodes at; must be finite
     * @param targetY     the y position the shell explodes at; must be finite
     * @param speed       how fast the shell flies, in tiles per second; must be positive and finite
     * @param damage      the hit points the explosion removes; must not be negative
     * @param blastRadius how far the explosion reaches from the target point, in
     *                    tile units; must be positive and finite
     * @param speedEffect the speed the explosion gives the people it hits, or null for no effect
     * @throws IllegalArgumentException if a position is not finite, speed or
     *                                  blastRadius is not positive and finite,
     *                                  or damage is negative
     */
    public Projectile(final double x,
                      final double y,
                      final double targetX,
                      final double targetY,
                      final double speed,
                      final int damage,
                      final double blastRadius,
                      final Speed speedEffect) {
        super(x, y);
        if (!Double.isFinite(targetX) || !Double.isFinite(targetY)) {
            throw new IllegalArgumentException("Target must be finite, got (" + targetX + ", " + targetY + ").");
        }
        if (!Double.isFinite(speed) || speed <= 0) {
            throw new IllegalArgumentException("speed must be positive and finite, got " + speed);
        }
        if (damage < 0) {
            throw new IllegalArgumentException("damage must not be negative, got " + damage);
        }
        if (!Double.isFinite(blastRadius) || blastRadius <= 0) {
            throw new IllegalArgumentException("blastRadius must be positive and finite, got " + blastRadius);
        }
        this.targetX = targetX;
        this.targetY = targetY;
        this.speed = speed;
        this.damage = damage;
        this.blastRadius = blastRadius;
        this.speedEffect = speedEffect;
        this.people = List.of();
        this.done = false;
    }


    /**
     * Flies the shell toward its target point, and explodes it there on arrival.
     *
     * @param deltaTime the time since the last update, in seconds; must not be negative
     * @return an empty list, since shells never create new entities
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    @Override
    public List<Entity> update(final double deltaTime) {
        validateDeltaTime(deltaTime);
        if (done) {
            return List.of();
        }

        final double reach = speed * deltaTime;
        final double dx = targetX - x;
        final double dy = targetY - y;
        final double distance = Math.hypot(dx, dy);
        if (distance <= reach) {
            x = targetX;
            y = targetY;
            explode();
        } else {
            x += dx / distance * reach;
            y += dy / distance * reach;
        }
        return List.of();
    }


    /**
     * Gives this shell the people currently on the map, so its explosion can find them.
     *
     * @param people everyone currently on the map; must not be null or contain null
     * @throws NullPointerException if people is null or contains null
     */
    public void setPeople(final List<Person> people) {
        this.people = List.copyOf(Objects.requireNonNull(people, "people must not be null"));
    }


    /**
     * Returns whether this shell has exploded.
     *
     * @return true once the shell has exploded and should be removed
     */
    public boolean isDone() {
        return done;
    }


    /**
     * Returns the x position this shell explodes at.
     *
     * @return the target x position, in tile units
     */
    public double getTargetX() {
        return targetX;
    }


    /**
     * Returns the y position this shell explodes at.
     *
     * @return the target y position, in tile units
     */
    public double getTargetY() {
        return targetY;
    }


    /**
     * Returns how fast this shell flies.
     *
     * @return the speed, in tiles per second, always positive
     */
    public double getSpeed() {
        return speed;
    }


    /**
     * Returns the hit points this shell's explosion removes.
     *
     * @return the damage, never negative
     */
    public int getDamage() {
        return damage;
    }


    /**
     * Returns how far this shell's explosion reaches.
     *
     * @return the blast radius, in tile units, always positive
     */
    public double getBlastRadius() {
        return blastRadius;
    }


    /**
     * Returns the speed this shell's explosion gives the people it hits.
     *
     * @return the speed effect, or null if it has none
     */
    public Speed getSpeedEffect() {
        return speedEffect;
    }


    /**
     * Returns a String describing this shell.
     *
     * @return a String with this shell's position, target, stats and state
     */
    @Override
    public String toString() {
        return "Projectile[x=" + x + ", y=" + y + ", targetX=" + targetX + ", targetY=" + targetY
                + ", speed=" + speed + ", damage=" + damage + ", blastRadius=" + blastRadius
                + ", speedEffect=" + speedEffect + ", done=" + done + "]";
    }


    private void explode() {
        for (final Person person : people) {
            if (!person.isDead() && !person.hasReachedEnd()
                    && Math.hypot(person.getX() - x, person.getY() - y) <= blastRadius) {
                person.takeDamage(damage);
                if (speedEffect != null && !person.isDead()) {
                    person.setSpeed(speedEffect);
                }
            }
        }
        done = true;
    }
}
