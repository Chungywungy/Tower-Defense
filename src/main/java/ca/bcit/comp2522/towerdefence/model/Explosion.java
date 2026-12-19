package ca.bcit.comp2522.towerdefence.model;

/**
 * A shell's explosion, for the view to draw as a flash.
 *
 * <p>{@code Game} reports each explosion to its listeners through
 * {@link GameListener#onExplosion(Explosion)}, after the explosion has done
 * its damage.
 *
 * @param x      where the shell exploded, in tile units
 * @param y      where the shell exploded, in tile units
 * @param radius how far the explosion reached, in tile units
 * @author Jake
 * @version 2026
 */
public record Explosion(double x, double y, double radius) {
}
