package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link SpawnEntry}.
 *
 * @author Fawaz
 * @version 2026
 */
class SpawnEntryTest {

    private static final PersonType TYPE = PersonType.ALLY;
    private static final Speed SPEED = Speed.NORMAL;
    private static final int HP = 10;
    private static final int DELAY_MS = 500;

    private static SpawnEntry sample() {
        return new SpawnEntry(TYPE, SPEED, HP, DELAY_MS);
    }


    // ---- constructor and getters ----

    @Test
    void constructorStoresEveryValue() {
        final SpawnEntry entry = new SpawnEntry(PersonType.INTRUDER, Speed.FAST, 7, 1500);

        assertEquals(PersonType.INTRUDER, entry.getType());
        assertEquals(Speed.FAST, entry.getSpeed());
        assertEquals(7, entry.getHp());
        assertEquals(1500, entry.getDelayMs());
    }

    @Test
    void constructorAcceptsZeroDelay() {
        final SpawnEntry entry = new SpawnEntry(TYPE, SPEED, HP, 0);

        assertEquals(0, entry.getDelayMs());
    }

    @Test
    void constructorAcceptsSmallestPositiveHp() {
        final SpawnEntry entry = new SpawnEntry(TYPE, SPEED, 1, DELAY_MS);

        assertEquals(1, entry.getHp());
    }

    @Test
    void constructorRejectsNullType() {
        assertThrows(NullPointerException.class, () -> new SpawnEntry(null, SPEED, HP, DELAY_MS));
    }

    @Test
    void constructorRejectsNullSpeed() {
        assertThrows(NullPointerException.class, () -> new SpawnEntry(TYPE, null, HP, DELAY_MS));
    }

    @Test
    void constructorRejectsZeroHp() {
        assertThrows(IllegalArgumentException.class, () -> new SpawnEntry(TYPE, SPEED, 0, DELAY_MS));
    }

    @Test
    void constructorRejectsNegativeHp() {
        assertThrows(IllegalArgumentException.class, () -> new SpawnEntry(TYPE, SPEED, -5, DELAY_MS));
    }

    @Test
    void constructorRejectsNegativeDelay() {
        assertThrows(IllegalArgumentException.class, () -> new SpawnEntry(TYPE, SPEED, HP, -1));
    }

    @Test
    void hpErrorMessageMentionsHp() {
        final IllegalArgumentException thrown =
                assertThrows(IllegalArgumentException.class, () -> new SpawnEntry(TYPE, SPEED, 0, DELAY_MS));

        assertTrue(thrown.getMessage().contains("hp"));
    }

    @Test
    void delayErrorMessageMentionsDelay() {
        final IllegalArgumentException thrown =
                assertThrows(IllegalArgumentException.class, () -> new SpawnEntry(TYPE, SPEED, HP, -1));

        assertTrue(thrown.getMessage().contains("delayMs"));
    }


    // ---- equals and hashCode ----

    @Test
    void entryEqualsItself() {
        final SpawnEntry entry = sample();

        assertEquals(entry, entry);
    }

    @Test
    void entriesWithTheSameValuesAreEqual() {
        assertEquals(sample(), sample());
    }

    @Test
    void equalEntriesHaveEqualHashCodes() {
        assertEquals(sample().hashCode(), sample().hashCode());
    }

    @Test
    void entriesWithDifferentTypesAreNotEqual() {
        assertNotEquals(sample(), new SpawnEntry(PersonType.INTRUDER, SPEED, HP, DELAY_MS));
    }

    @Test
    void entriesWithDifferentSpeedsAreNotEqual() {
        assertNotEquals(sample(), new SpawnEntry(TYPE, Speed.FAST, HP, DELAY_MS));
    }

    @Test
    void entriesWithDifferentHpAreNotEqual() {
        assertNotEquals(sample(), new SpawnEntry(TYPE, SPEED, HP + 1, DELAY_MS));
    }

    @Test
    void entriesWithDifferentDelaysAreNotEqual() {
        assertNotEquals(sample(), new SpawnEntry(TYPE, SPEED, HP, DELAY_MS + 1));
    }

    @Test
    void entryIsNotEqualToNull() {
        assertFalse(sample().equals(null));
    }

    @Test
    void entryIsNotEqualToAnObjectOfAnotherClass() {
        assertFalse(sample().equals("not an entry"));
    }


    // ---- toString ----

    @Test
    void toStringShowsEveryField() {
        final SpawnEntry entry = new SpawnEntry(PersonType.ALLY, Speed.SLOW, 2, 5);

        assertEquals("SpawnEntry[type=ALLY, speed=SLOW, hp=2, delayMs=5]", entry.toString());
    }
}
