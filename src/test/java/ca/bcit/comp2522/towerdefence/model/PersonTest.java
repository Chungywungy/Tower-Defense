package ca.bcit.comp2522.towerdefence.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PersonTest {

    private static final double EPSILON = 1e-9;
    private static final double SMALL_STEP = 0.01;

    /**
     * Path: (0,0) → (1,0) → (2,0) → (2,1) → (2,2) on a 4x3 grid.
     * Centre to centre it is 4 tiles long, so a NORMAL person (2 tiles/s) takes 2 seconds.
     */
    private GameMap map;


    @BeforeEach
    void setUp() {
        map = GameMap.fromWaypoints(4, 3, new int[][] {{0, 0}, {2, 0}, {2, 2}});
    }


    private Person newPerson(final Speed speed) {
        return new Person(PersonType.ALLY, 10, speed, map);
    }


    @Test
    void startsAtTheCentreOfTheStartTileHeadingForTheSecond() {
        final Person person = newPerson(Speed.NORMAL);
        assertEquals(0.5, person.getX(), EPSILON);
        assertEquals(0.5, person.getY(), EPSILON);
        assertEquals(map.getPath().get(1), person.getTargetTile());
        assertFalse(person.hasReachedEnd());
    }


    @Test
    void walksTheWholePathInOrder() {
        final Person person = newPerson(Speed.NORMAL);
        final List<Tile> visited = new ArrayList<>();
        visited.add(map.getStartTile());

        int steps = 0;
        while (!person.hasReachedEnd()) {
            final Tile before = person.getTargetTile();
            person.update(SMALL_STEP);
            if (person.getTargetTile() != before || person.hasReachedEnd()) {
                visited.add(before);
            }
            steps++;
            assertTrue(steps < 10_000, "person never reached the end");
        }

        assertEquals(map.getPath(), visited);
        assertEquals(2.5, person.getX(), EPSILON);
        assertEquals(2.5, person.getY(), EPSILON);
    }


    @Test
    void reachesTheEndAtTheExpectedTime() {
        final Person person = newPerson(Speed.NORMAL);
        // 4 tiles at 2 tiles/s is 2 seconds.
        person.update(1.95);
        assertFalse(person.hasReachedEnd());
        person.update(0.1);
        assertTrue(person.hasReachedEnd());
    }


    @Test
    void movesInAStraightLineTowardTheTarget() {
        final Person person = newPerson(Speed.NORMAL);
        person.update(0.25);
        assertEquals(1.0, person.getX(), EPSILON);
        assertEquals(0.5, person.getY(), EPSILON);
    }


    @Test
    void aLargeStepCarriesRoundTheCornerWithoutCuttingIt() {
        final Person person = newPerson(Speed.NORMAL);
        // 2.5 tiles: two tiles east to the corner at (2,0), then half a tile south.
        person.update(1.25);
        assertEquals(2.5, person.getX(), EPSILON);
        assertEquals(1.0, person.getY(), EPSILON);
        assertEquals(map.getTile(2, 1), person.getTargetTile());
    }


    @Test
    void oneHugeStepReachesTheEndAndStopsThere() {
        final Person person = newPerson(Speed.FAST);
        person.update(100);
        assertTrue(person.hasReachedEnd());
        assertEquals(2.5, person.getX(), EPSILON);
        assertEquals(2.5, person.getY(), EPSILON);
        assertEquals(map.getEndTile(), person.getTargetTile());
    }


    @Test
    void doesNotMoveAfterReachingTheEnd() {
        final Person person = newPerson(Speed.NORMAL);
        person.update(10);
        person.update(10);
        assertEquals(2.5, person.getX(), EPSILON);
        assertEquals(2.5, person.getY(), EPSILON);
        assertTrue(person.hasReachedEnd());
    }


    @Test
    void speedChangesHowFarAPersonWalks() {
        final Person slow = newPerson(Speed.SLOW);
        final Person fast = newPerson(Speed.FAST);
        slow.update(0.5);
        fast.update(0.5);
        assertEquals(0.5 + Speed.SLOW.getTilesPerSecond() * 0.5, slow.getX(), EPSILON);
        assertEquals(0.5 + Speed.FAST.getTilesPerSecond() * 0.5, fast.getX(), EPSILON);
    }


    @Test
    void setSpeedTakesEffectOnTheNextUpdate() {
        final Person person = newPerson(Speed.FAST);
        person.setSpeed(Speed.SLOW);
        person.update(0.5);
        assertEquals(Speed.SLOW, person.getSpeed());
        assertEquals(1.0, person.getX(), EPSILON);
    }


    @Test
    void zeroDeltaTimeDoesNothing() {
        final Person person = newPerson(Speed.NORMAL);
        person.update(0);
        assertEquals(0.5, person.getX(), EPSILON);
        assertEquals(0.5, person.getY(), EPSILON);
    }


    @Test
    void updateReturnsNoNewEntities() {
        assertTrue(newPerson(Speed.NORMAL).update(0.5).isEmpty());
    }


    @Test
    void updateRejectsBadDeltaTime() {
        final Person person = newPerson(Speed.NORMAL);
        assertThrows(IllegalArgumentException.class, () -> person.update(-0.1));
        assertThrows(IllegalArgumentException.class, () -> person.update(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> person.update(Double.POSITIVE_INFINITY));
    }


    @Test
    void aOneTilePathIsAlreadyAtTheEnd() {
        final GameMap tiny = GameMap.fromWaypoints(1, 1, new int[][] {{0, 0}});
        final Person person = new Person(PersonType.INTRUDER, 1, Speed.NORMAL, tiny);
        assertTrue(person.hasReachedEnd());
    }


    @Test
    void takeDamageKillsAtZeroHp() {
        final Person person = newPerson(Speed.NORMAL);
        person.takeDamage(4);
        assertEquals(6, person.getHp());
        assertFalse(person.isDead());
        person.takeDamage(6);
        assertEquals(0, person.getHp());
        assertTrue(person.isDead());
    }


    @Test
    void overkillClampsHpToZero() {
        final Person person = newPerson(Speed.NORMAL);
        person.takeDamage(100);
        assertEquals(0, person.getHp());
        assertTrue(person.isDead());
    }


    @Test
    void aDeadPersonStopsMovingAndNeverReachesTheEnd() {
        final Person person = newPerson(Speed.NORMAL);
        person.takeDamage(10);
        person.update(10);
        assertEquals(0.5, person.getX(), EPSILON);
        assertFalse(person.hasReachedEnd());
    }


    @Test
    void takeDamageRejectsNegativeDamage() {
        assertThrows(IllegalArgumentException.class, () -> newPerson(Speed.NORMAL).takeDamage(-1));
    }


    @Test
    void startsHiddenAndCanBeRevealed() {
        final Person person = newPerson(Speed.NORMAL);
        assertFalse(person.isRevealed());
        person.setReveal(true);
        assertTrue(person.isRevealed());
    }


    @Test
    void constructorValidatesArguments() {
        assertThrows(IllegalArgumentException.class, () -> new Person(PersonType.ALLY, 0, Speed.NORMAL, map));
        assertThrows(NullPointerException.class, () -> new Person(null, 1, Speed.NORMAL, map));
        assertThrows(NullPointerException.class, () -> new Person(PersonType.ALLY, 1, null, map));
        assertThrows(NullPointerException.class, () -> new Person(PersonType.ALLY, 1, Speed.NORMAL, null));
    }


    @Test
    void getTypeReturnsTheType() {
        assertEquals(PersonType.INTRUDER, new Person(PersonType.INTRUDER, 1, Speed.NORMAL, map).getType());
    }
}
