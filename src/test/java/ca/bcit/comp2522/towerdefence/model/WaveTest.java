package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WaveTest {

    private static SpawnEntry entry(final int delayMs) {
        return new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, delayMs);
    }

    @Test
    void rejectsEmptyList() {
        assertThrows(IllegalArgumentException.class, () -> new Wave(List.of()));
    }

    @Test
    void rejectsNullEntry() {
        final List<SpawnEntry> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> new Wave(withNull));
    }

    @Test
    void sortsEntriesByDelay() {
        final Wave wave = new Wave(List.of(entry(300), entry(100), entry(200)));
        assertEquals(List.of(entry(100), entry(200), entry(300)), wave.getEntries());
    }

    @Test
    void equalDelaysKeepTheirOrder() {
        final SpawnEntry first = new SpawnEntry(PersonType.ALLY, Speed.SLOW, 5, 100);
        final SpawnEntry second = new SpawnEntry(PersonType.INTRUDER, Speed.FAST, 5, 100);
        assertEquals(List.of(first, second), new Wave(List.of(first, second)).getEntries());
    }

    @Test
    void entriesCannotBeModified() {
        final Wave wave = new Wave(List.of(entry(0)));
        assertThrows(UnsupportedOperationException.class, () -> wave.getEntries().add(entry(1)));
    }

    @Test
    void laterChangesToTheSourceListDoNotAffectTheWave() {
        final List<SpawnEntry> source = new ArrayList<>(List.of(entry(0)));
        final Wave wave = new Wave(source);
        source.add(entry(50));
        assertEquals(1, wave.getEntries().size());
    }

    @Test
    void wavesFromEqualEntriesAreEqual() {
        final Wave a = new Wave(List.of(entry(0), entry(100)));
        final Wave b = new Wave(List.of(entry(0), entry(100)));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
