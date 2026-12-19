package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ScanTower} and the fading identities it gives people.
 *
 * <p>The tower stands on tile (2, 1) next to a straight path along row 0, as
 * in {@code TowerTest}, and has a range of 2.5 tiles.
 *
 * @author Fawaz
 * @version 2026
 */
class ScanTowerTest {

    private static final double DELTA = 1e-9;

    private final GameMap map = GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0});
    private final Tile towerTile = map.getTile(2, 1);


    private ScanTower tower() {
        return new ScanTower(towerTile, 2.5, 40, 1.0);
    }

    private Person person(final PersonType type) {
        return new Person(type, 10, Speed.NORMAL, map);
    }

    /** A person walked far enough down the path to be out of range. */
    private Person farAway() {
        final Person person = person(PersonType.INTRUDER);
        person.update(2.5);
        return person;
    }


    @Test
    void defaultTowerIsAnAreaScanner() {
        final ScanTower tower = new ScanTower(towerTile);

        assertEquals(TowerType.SCANNER, tower.getType());
        assertEquals(DeliveryType.AREA, tower.getDelivery());
        assertEquals(ScanTower.DEFAULT_FADE_SECONDS, tower.getFadeSeconds(), DELTA);
    }

    @Test
    void constructorRejectsNullTile() {
        assertThrows(NullPointerException.class, () -> new ScanTower(null));
    }

    @Test
    void scanRejectsNull() {
        assertThrows(NullPointerException.class, () -> tower().scan(null));
    }

    @Test
    void revealsEveryoneInRangeOfEitherType() {
        final Person ally = person(PersonType.ALLY);
        final Person intruder = person(PersonType.INTRUDER);

        tower().scan(List.of(ally, intruder));

        assertTrue(ally.isRevealed());
        assertTrue(intruder.isRevealed());
        assertEquals(1.0, intruder.getIdentityConfidence(), DELTA);
    }

    @Test
    void doesNotRevealPeopleOutOfRange() {
        final Person far = farAway();

        tower().scan(List.of(far));

        assertFalse(far.isRevealed());
    }

    @Test
    void doesNotRevealTheDeadOrThoseWhoHaveArrived() {
        final Person dead = person(PersonType.INTRUDER);
        dead.takeDamage(100);

        tower().scan(List.of(dead));

        assertFalse(dead.isRevealed());
    }

    @Test
    void revealsRegardlessOfAimOrTrigger() {
        final ScanTower tower = tower();
        final Person person = person(PersonType.INTRUDER);
        tower.setAim(9.0, 0.5);
        tower.setFiring(true);

        tower.scan(List.of(person));

        assertTrue(person.isRevealed());
    }

    @Test
    void neverFiresProjectiles() {
        final ScanTower tower = tower();
        tower.setTargets(List.of(person(PersonType.INTRUDER)));
        tower.setAim(1.5, 0.5);
        tower.setFiring(true);

        assertTrue(tower.update(1.0).isEmpty());
    }

    @Test
    void updateAloneRevealsNobody() {
        final ScanTower tower = tower();
        final Person person = person(PersonType.INTRUDER);
        tower.setTargets(List.of(person));

        tower.update(1.0);

        assertFalse(person.isRevealed());
    }

    @Test
    void inactiveScanTowerRevealsNobody() {
        final ScanTower tower = tower();
        final Person person = person(PersonType.INTRUDER);
        tower.setActive(false);

        tower.scan(List.of(person));

        assertFalse(person.isRevealed());
    }

    @Test
    void identityStaysCertainForTheHoldTimeAfterLeavingRange() {
        final Person person = person(PersonType.INTRUDER);
        tower().scan(List.of(person));

        person.update(Person.IDENTITY_HOLD_SECONDS);

        assertEquals(1.0, person.getIdentityConfidence(), DELTA);
    }

    @Test
    void identityFadesStraightDownOverTheFadeTime() {
        final Person person = person(PersonType.INTRUDER);
        tower().scan(List.of(person));
        person.update(Person.IDENTITY_HOLD_SECONDS);

        person.update(ScanTower.DEFAULT_FADE_SECONDS / 2);

        assertEquals(0.5, person.getIdentityConfidence(), DELTA);
        assertTrue(person.isRevealed());
    }

    @Test
    void identityIsUnknownOnceTheFadeIsOver() {
        final Person person = person(PersonType.INTRUDER);
        tower().scan(List.of(person));

        person.update(Person.IDENTITY_HOLD_SECONDS + ScanTower.DEFAULT_FADE_SECONDS);

        assertEquals(0.0, person.getIdentityConfidence(), DELTA);
        assertFalse(person.isRevealed());
    }

    @Test
    void scanningAgainRestartsTheHold() {
        final ScanTower tower = tower();
        final Person person = person(PersonType.INTRUDER);
        tower.scan(List.of(person));
        person.update(Person.IDENTITY_HOLD_SECONDS + 1.0);

        tower.scan(List.of(person));

        assertEquals(1.0, person.getIdentityConfidence(), DELTA);
    }

    @Test
    void upgradingLengthensTheFade() {
        final ScanTower tower = tower();
        tower.upgrade();
        final Person person = person(PersonType.INTRUDER);
        tower.scan(List.of(person));

        person.update(Person.IDENTITY_HOLD_SECONDS + ScanTower.DEFAULT_FADE_SECONDS);

        assertEquals(ScanTower.DEFAULT_FADE_SECONDS + ScanTower.FADE_PER_UPGRADE, tower.getFadeSeconds(), DELTA);
        assertTrue(person.isRevealed());
    }

    @Test
    void neverSeenPeopleAreUnknown() {
        final Person person = person(PersonType.ALLY);

        assertEquals(0.0, person.getIdentityConfidence(), DELTA);
        assertFalse(person.isRevealed());
    }

    @Test
    void hidingSomeoneMakesThemUnknownAtOnce() {
        final Person person = person(PersonType.ALLY);
        person.setReveal(true);

        person.setReveal(false);

        assertFalse(person.isRevealed());
    }

    @Test
    void seeRejectsAFadeThatIsNotPositive() {
        final Person person = person(PersonType.ALLY);

        assertThrows(IllegalArgumentException.class, () -> person.see(0.0));
        assertThrows(IllegalArgumentException.class, () -> person.see(Double.NaN));
    }

    @Test
    void gameRevealsPeopleNearItsScanTowers() {
        final Game game = new Game(map, List.of(new Wave(new ArrayList<>(List.of(
                new SpawnEntry(PersonType.INTRUDER, Speed.SLOW, 10, 0))))));
        game.placeTower(TowerType.SCANNER, map.getTile(1, 1));

        game.tick(0.1);
        game.tick(0.1);
        game.tick(0.1);

        final Person person = (Person) game.getEntities().stream()
                .filter(Person.class::isInstance).findFirst().orElseThrow();
        assertTrue(person.isRevealed());
    }
}
