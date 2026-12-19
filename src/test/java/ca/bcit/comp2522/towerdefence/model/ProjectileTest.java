package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Projectile}, the shell an area tower fires.
 *
 * <p>The map is a straight path along row 0, from (0, 0) to (9, 0), so a
 * person starts at (0.5, 0.5) and a normal-speed person walks two tiles per
 * second. Most shells start at (0.5, 1.5) and land on the start tile's centre.
 *
 * @author Fawaz
 * @version 2026
 */
class ProjectileTest {

    private static final double TOLERANCE = 1e-9;
    private static final int HP = 10;
    private static final int DAMAGE = 4;
    private static final double SPEED = 2.0;
    private static final double BLAST = 1.0;

    private final GameMap map = GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0});


    // ---- helpers ----

    /** A shell from (0.5, 1.5) to (0.5, 0.5), one tile away. */
    private Projectile shell() {
        return shell(null);
    }

    private Projectile shell(final Speed speedEffect) {
        return new Projectile(0.5, 1.5, 0.5, 0.5, SPEED, DAMAGE, BLAST, speedEffect);
    }

    /** A person this far along the path from its start, in tiles. */
    private Person personAt(final PersonType type, final double tilesAlong) {
        final Person person = new Person(type, HP, Speed.NORMAL, map);
        person.update(tilesAlong / Speed.NORMAL.getTilesPerSecond());
        return person;
    }


    // ---- construction ----

    @Test
    void newShellHasTheGivenValues() {
        final Projectile shell = shell(Speed.SLOW);

        assertEquals(0.5, shell.getX(), TOLERANCE);
        assertEquals(1.5, shell.getY(), TOLERANCE);
        assertEquals(0.5, shell.getTargetX(), TOLERANCE);
        assertEquals(0.5, shell.getTargetY(), TOLERANCE);
        assertEquals(SPEED, shell.getSpeed(), TOLERANCE);
        assertEquals(DAMAGE, shell.getDamage());
        assertEquals(BLAST, shell.getBlastRadius(), TOLERANCE);
        assertEquals(Speed.SLOW, shell.getSpeedEffect());
        assertFalse(shell.isDone());
    }

    @Test
    void constructorRejectsATargetThatIsNotFinite() {
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(0, 0, Double.NaN, 0, SPEED, DAMAGE, BLAST, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(0, 0, 0, Double.POSITIVE_INFINITY, SPEED, DAMAGE, BLAST, null));
    }

    @Test
    void constructorRejectsASpeedThatIsNotPositiveAndFinite() {
        assertThrows(IllegalArgumentException.class, () -> new Projectile(0, 0, 1, 1, 0, DAMAGE, BLAST, null));
        assertThrows(IllegalArgumentException.class, () -> new Projectile(0, 0, 1, 1, -1, DAMAGE, BLAST, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(0, 0, 1, 1, Double.NaN, DAMAGE, BLAST, null));
    }

    @Test
    void constructorRejectsNegativeDamage() {
        assertThrows(IllegalArgumentException.class, () -> new Projectile(0, 0, 1, 1, SPEED, -1, BLAST, null));
    }

    @Test
    void constructorRejectsABlastRadiusThatIsNotPositiveAndFinite() {
        assertThrows(IllegalArgumentException.class, () -> new Projectile(0, 0, 1, 1, SPEED, DAMAGE, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(0, 0, 1, 1, SPEED, DAMAGE, Double.NaN, null));
    }

    @Test
    void constructorRejectsAStartThatIsNotFinite() {
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(Double.NaN, 0, 1, 1, SPEED, DAMAGE, BLAST, null));
    }


    // ---- flight ----

    @Test
    void shellFliesTowardItsTargetAtItsSpeed() {
        final Projectile shell = new Projectile(0.5, 0.5, 4.5, 0.5, SPEED, DAMAGE, BLAST, null);

        shell.update(1.0);

        assertEquals(2.5, shell.getX(), TOLERANCE);
        assertEquals(0.5, shell.getY(), TOLERANCE);
        assertFalse(shell.isDone());
    }

    @Test
    void shellLandsExactlyOnItsTargetEvenWithALargeTimeStep() {
        final Projectile shell = shell();

        shell.update(10.0);

        assertEquals(0.5, shell.getX(), TOLERANCE);
        assertEquals(0.5, shell.getY(), TOLERANCE);
        assertTrue(shell.isDone());
    }

    @Test
    void shellThatStartsOnItsTargetExplodesOnItsFirstUpdate() {
        final Projectile shell = new Projectile(0.5, 0.5, 0.5, 0.5, SPEED, DAMAGE, BLAST, null);
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        shell.setPeople(List.of(person));

        shell.update(0.0);

        assertTrue(shell.isDone());
        assertEquals(HP - DAMAGE, person.getHp());
    }

    @Test
    void shellNeverCreatesEntities() {
        final Projectile shell = shell();

        assertTrue(shell.update(0.1).isEmpty());
        assertTrue(shell.update(10.0).isEmpty());
    }

    @Test
    void updateRejectsATimeStepThatIsNegativeOrNotFinite() {
        assertThrows(IllegalArgumentException.class, () -> shell().update(-0.1));
        assertThrows(IllegalArgumentException.class, () -> shell().update(Double.NaN));
    }


    // ---- the explosion ----

    @Test
    void shellHurtsNobodyBeforeItLands() {
        final Projectile shell = shell();
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        shell.setPeople(List.of(person));

        shell.update(0.1);

        assertEquals(HP, person.getHp());
    }

    @Test
    void explosionHurtsEveryoneInTheBlastAlliesIncluded() {
        final Projectile shell = shell();
        final Person ally = personAt(PersonType.ALLY, 0.0);
        final Person intruder = personAt(PersonType.INTRUDER, 0.5);
        shell.setPeople(List.of(ally, intruder));

        shell.update(10.0);

        assertEquals(HP - DAMAGE, ally.getHp());
        assertEquals(HP - DAMAGE, intruder.getHp());
    }

    @Test
    void explosionReachesExactlyToTheBlastRadius() {
        final Projectile shell = shell();
        final Person atEdge = personAt(PersonType.INTRUDER, BLAST);
        shell.setPeople(List.of(atEdge));

        shell.update(10.0);

        assertEquals(HP - DAMAGE, atEdge.getHp());
    }

    @Test
    void explosionMissesPeopleOutsideTheBlast() {
        final Projectile shell = shell();
        final Person far = personAt(PersonType.INTRUDER, BLAST + 0.5);
        shell.setPeople(List.of(far));

        shell.update(10.0);

        assertEquals(HP, far.getHp());
    }

    @Test
    void explosionLeavesPeopleWhoReachedTheEndAlone() {
        final GameMap oneTile = GameMap.fromWaypoints(1, 1, new int[]{0, 0});
        final Person arrived = new Person(PersonType.INTRUDER, HP, Speed.NORMAL, oneTile);
        assertTrue(arrived.hasReachedEnd());
        final Projectile shell = new Projectile(0.5, 0.5, 0.5, 0.5, SPEED, DAMAGE, BLAST, null);
        shell.setPeople(List.of(arrived));

        shell.update(0.0);

        assertEquals(HP, arrived.getHp());
    }

    @Test
    void explosionCanKill() {
        final Projectile shell = new Projectile(0.5, 1.5, 0.5, 0.5, SPEED, HP, BLAST, null);
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        shell.setPeople(List.of(person));

        shell.update(10.0);

        assertTrue(person.isDead());
    }

    @Test
    void explosionAppliesTheSpeedEffectToSurvivorsOnly() {
        final Projectile shell = new Projectile(0.5, 1.5, 0.5, 0.5, SPEED, DAMAGE, BLAST, Speed.SLOW);
        final Person survivor = personAt(PersonType.INTRUDER, 0.0);
        final Person victim = new Person(PersonType.INTRUDER, DAMAGE, Speed.NORMAL, map);
        shell.setPeople(List.of(survivor, victim));

        shell.update(10.0);

        assertEquals(Speed.SLOW, survivor.getSpeed());
        assertTrue(victim.isDead());
        assertEquals(Speed.NORMAL, victim.getSpeed());
    }

    @Test
    void aShellExplodesOnlyOnce() {
        final Projectile shell = shell();
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        shell.setPeople(List.of(person));
        shell.update(10.0);

        shell.update(10.0);

        assertEquals(HP - DAMAGE, person.getHp());
    }

    @Test
    void aShellWithNoPeopleExplodesHarmlessly() {
        final Projectile shell = shell();

        shell.update(10.0);

        assertTrue(shell.isDone());
    }

    @Test
    void setPeopleKeepsItsOwnCopyOfTheList() {
        final Projectile shell = shell();
        final Person person = personAt(PersonType.INTRUDER, 0.0);
        final List<Person> people = new ArrayList<>(List.of(person));
        shell.setPeople(people);

        people.clear();
        shell.update(10.0);

        assertEquals(HP - DAMAGE, person.getHp());
    }

    @Test
    void setPeopleRejectsNull() {
        assertThrows(NullPointerException.class, () -> shell().setPeople(null));
    }
}
