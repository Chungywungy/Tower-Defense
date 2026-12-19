package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the shared behaviour in {@link Tower}: aiming, the trigger, the
 * cooldown, the active flag, who counts as in range, and upgrades.
 *
 * <p>{@code Tower} is abstract, so these tests use {@link TestTower}, which
 * counts how often it fires and can be told whether its shots succeed.
 *
 * <p>The map is a straight path along row 0, from (0, 0) to (9, 0). The tower
 * stands on tile (2, 1), so its centre is (2.5, 1.5). A person starts at
 * (0.5, 0.5), about 2.24 tiles from the tower, and a normal-speed person walks
 * two tiles per second.
 *
 * @author Fawaz
 * @version 2026
 */
class TowerTest {

    private static final double TOLERANCE = 1e-9;
    private static final double RANGE = 2.5;
    private static final double FIRE_INTERVAL = 1.0;
    private static final int PRICE = 30;

    private final GameMap map = GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0});
    private final Tile towerTile = map.getTile(2, 1);


    /** The simplest concrete tower: it counts its shots and makes a shell each time. */
    private static final class TestTower extends Tower {
        private int fires;
        private boolean succeeds = true;

        TestTower(final Tile tile, final double range, final double fireInterval) {
            super(tile, range, DeliveryType.PRECISION, PRICE, fireInterval);
        }

        @Override
        protected boolean fire(final List<Entity> created) {
            fires++;
            if (succeeds) {
                created.add(new Projectile(x, y, getAimX(), getAimY(), 1.0, 1, 1.0, null));
            }
            return succeeds;
        }

        @Override
        public TowerType getType() {
            return TowerType.ATTACKER;
        }

        List<Person> peopleInRange() {
            return getPeopleInRange();
        }

        List<Person> livingPeople() {
            return getLivingPeople();
        }
    }


    // ---- helpers ----

    private TestTower tower() {
        return new TestTower(towerTile, RANGE, FIRE_INTERVAL);
    }

    /** A tower aimed at the path with its trigger held, ready to fire. */
    private TestTower armed() {
        final TestTower tower = tower();
        tower.setAim(2.5, 0.5);
        tower.setFiring(true);
        return tower;
    }

    private Person person(final PersonType type) {
        return new Person(type, 10, Speed.NORMAL, map);
    }

    /** A person walked far enough down the path to be out of the tower's range. */
    private Person farAway() {
        final Person person = person(PersonType.INTRUDER);
        person.update(2.5);
        return person;
    }


    // ---- construction ----

    @Test
    void constructorRejectsNullTile() {
        assertThrows(NullPointerException.class, () -> new TestTower(null, RANGE, FIRE_INTERVAL));
    }

    @Test
    void constructorRejectsARangeThatIsNotPositiveAndFinite() {
        assertThrows(IllegalArgumentException.class, () -> new TestTower(towerTile, 0, FIRE_INTERVAL));
        assertThrows(IllegalArgumentException.class, () -> new TestTower(towerTile, -1, FIRE_INTERVAL));
        assertThrows(IllegalArgumentException.class, () -> new TestTower(towerTile, Double.NaN, FIRE_INTERVAL));
        assertThrows(IllegalArgumentException.class,
                () -> new TestTower(towerTile, Double.POSITIVE_INFINITY, FIRE_INTERVAL));
    }

    @Test
    void constructorRejectsAFireIntervalThatIsNotPositiveAndFinite() {
        assertThrows(IllegalArgumentException.class, () -> new TestTower(towerTile, RANGE, 0));
        assertThrows(IllegalArgumentException.class, () -> new TestTower(towerTile, RANGE, -1));
        assertThrows(IllegalArgumentException.class, () -> new TestTower(towerTile, RANGE, Double.NaN));
    }

    @Test
    void newTowerStandsAtTheCentreOfItsTile() {
        final Tower tower = tower();

        assertEquals(2.5, tower.getX(), TOLERANCE);
        assertEquals(1.5, tower.getY(), TOLERANCE);
    }

    @Test
    void newTowerHasTheExpectedDefaults() {
        final Tower tower = tower();

        assertEquals(1, tower.getLevel());
        assertTrue(tower.isActive());
        assertFalse(tower.isFiring());
        assertFalse(tower.hasAim());
        assertTrue(Double.isNaN(tower.getAimX()));
        assertTrue(Double.isNaN(tower.getAimY()));
        assertEquals(RANGE, tower.getRange(), TOLERANCE);
        assertEquals(FIRE_INTERVAL, tower.getFireInterval(), TOLERANCE);
        assertEquals(PRICE, tower.getPrice());
        assertEquals(DeliveryType.PRECISION, tower.getDelivery());
        assertTrue(tower.canUpgrade());
    }


    // ---- aiming ----

    @Test
    void setAimStoresTheAimPoint() {
        final Tower tower = tower();

        tower.setAim(4.25, 0.75);

        assertTrue(tower.hasAim());
        assertEquals(4.25, tower.getAimX(), TOLERANCE);
        assertEquals(0.75, tower.getAimY(), TOLERANCE);
    }

    @Test
    void aNewAimReplacesTheOldOne() {
        final Tower tower = tower();
        tower.setAim(1.0, 1.0);

        tower.setAim(7.0, 0.5);

        assertEquals(7.0, tower.getAimX(), TOLERANCE);
        assertEquals(0.5, tower.getAimY(), TOLERANCE);
    }

    @Test
    void setAimRejectsAPointThatIsNotFinite() {
        final Tower tower = tower();

        assertThrows(IllegalArgumentException.class, () -> tower.setAim(Double.NaN, 0.5));
        assertThrows(IllegalArgumentException.class, () -> tower.setAim(0.5, Double.POSITIVE_INFINITY));
        assertFalse(tower.hasAim());
    }

    @Test
    void clearAimRemovesTheAimPoint() {
        final Tower tower = tower();
        tower.setAim(2.5, 0.5);

        tower.clearAim();

        assertFalse(tower.hasAim());
        assertTrue(Double.isNaN(tower.getAimX()));
    }


    // ---- firing ----

    @Test
    void anAimedTowerWithItsTriggerHeldFiresOnItsFirstUpdate() {
        final TestTower tower = armed();

        final List<Entity> created = tower.update(0.0);

        assertEquals(1, tower.fires);
        assertEquals(1, created.size());
    }

    @Test
    void anUnaimedTowerNeverFires() {
        final TestTower tower = tower();
        tower.setFiring(true);

        tower.update(5.0);

        assertEquals(0, tower.fires);
    }

    @Test
    void anAimedTowerDoesNotFireUntilItsTriggerIsHeld() {
        final TestTower tower = tower();
        tower.setAim(2.5, 0.5);

        tower.update(5.0);

        assertEquals(0, tower.fires);
    }

    @Test
    void releasingTheTriggerStopsFiring() {
        final TestTower tower = armed();
        tower.update(0.0);

        tower.setFiring(false);
        tower.update(5.0);

        assertEquals(1, tower.fires);
        assertFalse(tower.isFiring());
    }

    @Test
    void clearingTheAimStopsFiring() {
        final TestTower tower = armed();
        tower.update(0.0);

        tower.clearAim();
        tower.update(5.0);

        assertEquals(1, tower.fires);
    }

    @Test
    void towerWaitsForItsFireIntervalBeforeFiringAgain() {
        final TestTower tower = armed();
        tower.update(0.0);

        tower.update(FIRE_INTERVAL / 2);
        assertEquals(1, tower.fires);

        tower.update(FIRE_INTERVAL / 2);
        assertEquals(2, tower.fires);
    }

    @Test
    void aLongTimeStepFiresOnlyOnce() {
        final TestTower tower = armed();

        tower.update(10 * FIRE_INTERVAL);

        assertEquals(1, tower.fires);
    }

    @Test
    void aShotThatFailsLeavesTheTowerReady() {
        final TestTower tower = armed();
        tower.succeeds = false;

        final List<Entity> created = tower.update(0.0);
        tower.update(0.0);

        assertEquals(2, tower.fires);
        assertTrue(created.isEmpty());
    }

    @Test
    void aTowerAimedAtNobodyStillFiresAndUsesItsCooldown() {
        final TestTower tower = armed();
        tower.setTargets(List.of());

        tower.update(0.0);
        tower.update(0.0);

        assertEquals(1, tower.fires);
    }

    @Test
    void inactiveTowerDoesNotFire() {
        final TestTower tower = armed();
        tower.setActive(false);

        tower.update(5.0);

        assertEquals(0, tower.fires);
        assertFalse(tower.isActive());
    }

    @Test
    void reactivatedTowerFiresStraightAway() {
        final TestTower tower = armed();
        tower.update(0.0);
        tower.setActive(false);
        tower.update(FIRE_INTERVAL);

        tower.setActive(true);
        tower.update(0.0);

        assertEquals(2, tower.fires);
    }

    @Test
    void updateRejectsATimeStepThatIsNegativeOrNotFinite() {
        assertThrows(IllegalArgumentException.class, () -> tower().update(-0.1));
        assertThrows(IllegalArgumentException.class, () -> tower().update(Double.NaN));
    }


    // ---- who counts as in range ----

    @Test
    void towerHasNobodyInRangeBeforeItIsGivenAnyPeople() {
        assertTrue(tower().peopleInRange().isEmpty());
    }

    @Test
    void peopleInRangeIncludesBothTypesAndLeavesOutPeopleTooFarAway() {
        final TestTower tower = tower();
        final Person ally = person(PersonType.ALLY);
        final Person intruder = person(PersonType.INTRUDER);
        final Person far = farAway();
        tower.setTargets(List.of(ally, far, intruder));

        assertEquals(List.of(ally, intruder), tower.peopleInRange());
    }

    @Test
    void aPersonExactlyAtTheEdgeOfTheRangeIsInRange() {
        final double edge = Math.hypot(2.0, 1.0);
        final TestTower tower = new TestTower(towerTile, edge, FIRE_INTERVAL);
        final Person person = person(PersonType.ALLY);
        tower.setTargets(List.of(person));

        assertEquals(List.of(person), tower.peopleInRange());
    }

    @Test
    void deadPeopleAndPeopleWhoReachedTheEndAreLeftOut() {
        final TestTower tower = tower();
        final Person dead = person(PersonType.INTRUDER);
        dead.takeDamage(100);
        final Person arrived = person(PersonType.ALLY);
        arrived.update(100.0);
        assertTrue(arrived.hasReachedEnd());
        tower.setTargets(List.of(dead, arrived));

        assertTrue(tower.peopleInRange().isEmpty());
        assertTrue(tower.livingPeople().isEmpty());
    }

    @Test
    void livingPeopleIncludesPeopleOutOfRange() {
        final TestTower tower = tower();
        final Person near = person(PersonType.ALLY);
        final Person far = farAway();
        tower.setTargets(List.of(near, far));

        assertEquals(List.of(near, far), tower.livingPeople());
    }

    @Test
    void setTargetsKeepsItsOwnCopyOfTheList() {
        final TestTower tower = tower();
        final List<Person> people = new ArrayList<>(List.of(person(PersonType.ALLY)));
        tower.setTargets(people);

        people.clear();

        assertEquals(1, tower.peopleInRange().size());
    }

    @Test
    void setTargetsRejectsNull() {
        assertThrows(NullPointerException.class, () -> tower().setTargets(null));
    }


    // ---- upgrades ----

    @Test
    void upgradeRaisesTheLevelExtendsTheRangeAndShortensTheInterval() {
        final Tower tower = tower();

        tower.upgrade();

        assertEquals(2, tower.getLevel());
        assertTrue(tower.getRange() > RANGE);
        assertTrue(tower.getFireInterval() < FIRE_INTERVAL);
    }

    @Test
    void upgradingKeepsTheAimAndTrigger() {
        final Tower tower = armed();

        tower.upgrade();

        assertTrue(tower.hasAim());
        assertTrue(tower.isFiring());
    }

    @Test
    void upgradePriceGrowsWithTheLevel() {
        final Tower tower = tower();
        final int firstUpgrade = tower.getUpgradePrice();

        tower.upgrade();

        assertEquals(PRICE, firstUpgrade);
        assertTrue(tower.getUpgradePrice() > firstUpgrade);
    }

    @Test
    void towerCannotBeUpgradedPastTheMaximumLevel() {
        final Tower tower = tower();
        while (tower.canUpgrade()) {
            tower.upgrade();
        }

        assertEquals(Tower.MAX_LEVEL, tower.getLevel());
        assertThrows(IllegalStateException.class, tower::upgrade);
        assertThrows(IllegalStateException.class, tower::getUpgradePrice);
    }
}
