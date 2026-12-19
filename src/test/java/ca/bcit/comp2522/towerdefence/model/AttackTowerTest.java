package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link AttackTower}: hitscan shots from a precision tower and
 * shells from an area tower.
 *
 * <p>Most tests use a path along row 0 that starts at (1, 0), with the tower
 * on tile (0, 0) just before it. The tower's centre, (0.5, 0.5), is in line
 * with the path, so a tower aimed down the path at (9.5, 0.5) shoots straight
 * along it. A person starts at (1.5, 0.5), one tile from the tower, and a
 * normal-speed person walks two tiles per second. The default range is 2.5,
 * so the shot reaches (3.0, 0.5).
 *
 * @author Fawaz
 * @version 2026
 */
class AttackTowerTest {

    private static final double TOLERANCE = 1e-9;
    private static final int HP = 10;
    private static final int DAMAGE = 5;
    private static final double RANGE = 2.5;

    private final GameMap map = GameMap.fromWaypoints(10, 2, new int[]{1, 0}, new int[]{9, 0});
    private final Tile towerTile = map.getTile(0, 0);


    // ---- helpers ----

    private AttackTower precision() {
        return new AttackTower(towerTile);
    }

    private AttackTower area() {
        return new AttackTower(towerTile, RANGE, DeliveryType.AREA, 50, 1.0, DAMAGE, null);
    }

    /** A person this far along the path from its start, in tiles. */
    private Person personAt(final PersonType type, final double tilesAlong) {
        final Person person = new Person(type, HP, Speed.NORMAL, map);
        person.update(tilesAlong / Speed.NORMAL.getTilesPerSecond());
        return person;
    }

    /** Gives the tower these people, aims it down the path, and fires it once. */
    private List<Entity> fireDownThePath(final AttackTower tower, final Person... people) {
        tower.setTargets(List.of(people));
        tower.setAim(9.5, 0.5);
        tower.setFiring(true);
        return tower.update(0.0);
    }


    // ---- construction ----

    @Test
    void defaultTowerIsAPrecisionAttacker() {
        final AttackTower tower = precision();

        assertEquals(TowerType.ATTACKER, tower.getType());
        assertEquals(DeliveryType.PRECISION, tower.getDelivery());
        assertEquals(DAMAGE, tower.getDamage());
        assertEquals(RANGE, tower.getRange(), TOLERANCE);
        assertNull(tower.getSpeedEffect());
    }

    @Test
    void constructorRejectsNegativeDamage() {
        assertThrows(IllegalArgumentException.class,
                () -> new AttackTower(towerTile, RANGE, DeliveryType.PRECISION, 50, 1.0, -1, null));
    }

    @Test
    void constructorRejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> new AttackTower(null));
        assertThrows(NullPointerException.class,
                () -> new AttackTower(towerTile, RANGE, null, 50, 1.0, DAMAGE, null));
    }


    // ---- precision: hitscan shots ----

    @Test
    void aPrecisionShotHitsAPersonOnTheLine() {
        final Person person = personAt(PersonType.INTRUDER, 1.0);

        final List<Entity> created = fireDownThePath(precision(), person);

        assertEquals(HP - DAMAGE, person.getHp());
        assertTrue(created.isEmpty());
    }

    @Test
    void aPrecisionShotHitsOnlyTheNearestPersonOnTheLine() {
        final Person near = personAt(PersonType.INTRUDER, 0.0);
        final Person far = personAt(PersonType.INTRUDER, 1.0);

        fireDownThePath(precision(), far, near);

        assertEquals(HP - DAMAGE, near.getHp());
        assertEquals(HP, far.getHp());
    }

    @Test
    void aPrecisionShotHitsAlliesToo() {
        final Person ally = personAt(PersonType.ALLY, 0.5);

        fireDownThePath(precision(), ally);

        assertEquals(HP - DAMAGE, ally.getHp());
    }

    @Test
    void aPrecisionShotHitsUnrevealedPeople() {
        final Person person = personAt(PersonType.INTRUDER, 0.5);
        assertFalse(person.isRevealed());

        fireDownThePath(precision(), person);

        assertEquals(HP - DAMAGE, person.getHp());
    }

    @Test
    void aPrecisionShotDoesNotReachPastTheRange() {
        final Person person = personAt(PersonType.INTRUDER, 2.0);

        fireDownThePath(precision(), person);

        assertEquals(HP, person.getHp());
    }

    @Test
    void aPrecisionShotMissesSomeoneBehindTheTower() {
        final AttackTower tower = precision();
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        tower.setTargets(List.of(person));
        tower.setAim(-5.0, 0.5);
        tower.setFiring(true);

        tower.update(0.0);

        assertEquals(HP, person.getHp());
    }

    @Test
    void aPrecisionShotMissesSomeoneOffTheLine() {
        final AttackTower tower = new AttackTower(map.getTile(1, 1));
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        tower.setTargets(List.of(person));
        tower.setAim(5.5, 1.5);
        tower.setFiring(true);

        tower.update(0.0);

        assertEquals(HP, person.getHp());
    }

    @Test
    void aPrecisionShotHitsSomeoneJustInsideTheHitRadius() {
        final AttackTower tower = new AttackTower(map.getTile(1, 1));
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        tower.setTargets(List.of(person));
        final double across = AttackTower.HIT_RADIUS - 0.01;
        tower.setAim(1.5 + across / Math.sqrt(1 - across * across), 0.5);
        tower.setFiring(true);

        tower.update(0.0);

        assertEquals(HP - DAMAGE, person.getHp());
    }

    @Test
    void aPrecisionShotSkipsTheDeadAndHitsTheNextPerson() {
        final Person dead = personAt(PersonType.INTRUDER, 0.0);
        dead.takeDamage(HP);
        final Person behind = personAt(PersonType.INTRUDER, 1.0);

        fireDownThePath(precision(), dead, behind);

        assertEquals(HP - DAMAGE, behind.getHp());
    }

    @Test
    void aPrecisionShotCanKill() {
        final Person person = new Person(PersonType.INTRUDER, DAMAGE, Speed.NORMAL, map);

        fireDownThePath(precision(), person);

        assertTrue(person.isDead());
    }

    @Test
    void aPrecisionHitAppliesTheSpeedEffectToASurvivor() {
        final AttackTower slower = new AttackTower(towerTile, RANGE, DeliveryType.PRECISION, 50, 1.0, 1, Speed.SLOW);
        final Person person = personAt(PersonType.INTRUDER, 0.5);

        fireDownThePath(slower, person);

        assertEquals(Speed.SLOW, person.getSpeed());
    }

    @Test
    void aPrecisionShotThatKillsDoesNotChangeTheSpeed() {
        final AttackTower slower = new AttackTower(towerTile, RANGE, DeliveryType.PRECISION, 50, 1.0, HP,
                Speed.SLOW);
        final Person person = personAt(PersonType.INTRUDER, 0.5);

        fireDownThePath(slower, person);

        assertTrue(person.isDead());
        assertEquals(Speed.NORMAL, person.getSpeed());
    }


    // ---- precision: recorded shots ----

    @Test
    void aHitIsRecordedAsAShotEndingAtThePerson() {
        final AttackTower tower = precision();
        final Person person = personAt(PersonType.INTRUDER, 1.0);

        fireDownThePath(tower, person);
        final List<Shot> shots = tower.takeShots();

        assertEquals(1, shots.size());
        final Shot shot = shots.get(0);
        assertTrue(shot.hit());
        assertEquals(0.5, shot.fromX(), TOLERANCE);
        assertEquals(0.5, shot.fromY(), TOLERANCE);
        assertEquals(person.getX(), shot.toX(), TOLERANCE);
        assertEquals(0.5, shot.toY(), TOLERANCE);
    }

    @Test
    void aMissIsRecordedAsAShotToTheEndOfTheRange() {
        final AttackTower tower = precision();

        fireDownThePath(tower);
        final Shot shot = tower.takeShots().get(0);

        assertFalse(shot.hit());
        assertEquals(0.5 + RANGE, shot.toX(), TOLERANCE);
        assertEquals(0.5, shot.toY(), TOLERANCE);
    }

    @Test
    void takeShotsForgetsTheShotsItReturns() {
        final AttackTower tower = precision();
        fireDownThePath(tower);

        tower.takeShots();

        assertTrue(tower.takeShots().isEmpty());
    }

    @Test
    void aTowerAimedAtItsOwnCentreDoesNotFire() {
        final AttackTower tower = precision();
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        tower.setTargets(List.of(person));
        tower.setAim(0.5, 0.5);
        tower.setFiring(true);

        tower.update(0.0);

        assertTrue(tower.takeShots().isEmpty());
        assertEquals(HP, person.getHp());
    }

    @Test
    void anUnaimedTowerDoesNotShootEvenWithPeopleInRange() {
        final AttackTower tower = precision();
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        tower.setTargets(List.of(person));
        tower.setFiring(true);

        tower.update(1.0);

        assertEquals(HP, person.getHp());
        assertTrue(tower.takeShots().isEmpty());
    }


    // ---- area: shells ----

    @Test
    void anAreaTowerFiresAShellAtItsAimPoint() {
        final AttackTower tower = area();
        tower.setAim(2.0, 0.5);
        tower.setFiring(true);

        final List<Entity> created = tower.update(0.0);

        assertEquals(1, created.size());
        assertTrue(created.get(0) instanceof Projectile);
        final Projectile shell = (Projectile) created.get(0);
        assertEquals(2.0, shell.getTargetX(), TOLERANCE);
        assertEquals(0.5, shell.getTargetY(), TOLERANCE);
        assertEquals(0.5, shell.getX(), TOLERANCE);
        assertEquals(DAMAGE, shell.getDamage());
        assertEquals(AttackTower.SHELL_SPEED, shell.getSpeed(), TOLERANCE);
        assertTrue(shell.getBlastRadius() > 0);
    }

    @Test
    void aShellAimedPastTheRangeLandsAtTheEdgeOfTheRange() {
        final AttackTower tower = area();
        tower.setAim(9.5, 0.5);
        tower.setFiring(true);

        final Projectile shell = (Projectile) tower.update(0.0).get(0);

        assertEquals(0.5 + RANGE, shell.getTargetX(), TOLERANCE);
        assertEquals(0.5, shell.getTargetY(), TOLERANCE);
    }

    @Test
    void anAreaTowerDoesNotHurtAnyoneUntilItsShellLands() {
        final AttackTower tower = area();
        final Person person = personAt(PersonType.INTRUDER, 0.5);

        fireDownThePath(tower, person);

        assertEquals(HP, person.getHp());
        assertTrue(tower.takeShots().isEmpty());
    }


    // ---- upgrades ----

    @Test
    void upgradingAddsDamage() {
        final AttackTower tower = precision();

        tower.upgrade();

        assertTrue(tower.getDamage() > DAMAGE);
        assertEquals(2, tower.getLevel());
    }
}
