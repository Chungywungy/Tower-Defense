package ca.bcit.comp2522.towerdefence.model;

/**
 * One hitscan shot from a precision attack tower, for the view to draw as a
 * tracer.
 *
 * <p>{@code Game} reports each shot to its listeners through
 * {@link GameListener#onShot(Shot)}. The shot itself has already done its
 * damage by then; this record only says where it went.
 *
 * @param fromX where the shot started, in tile units
 * @param fromY where the shot started, in tile units
 * @param toX   where the shot ended: the point where it hit someone, or the
 *              end of the tower's range if it hit nobody
 * @param toY   where the shot ended, in tile units
 * @param hit   true if the shot hit someone at its end point
 * @author Jake
 * @version 2026
 */
public record Shot(double fromX, double fromY, double toX, double toY, boolean hit) {
}
