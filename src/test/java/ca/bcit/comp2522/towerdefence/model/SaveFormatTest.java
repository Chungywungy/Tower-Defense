package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link SaveFormat} and the checks in {@link SaveData}.
 *
 * @author Jake
 * @version 2026
 */
class SaveFormatTest {

    private static final SaveData SAMPLE = new SaveData("default-v1", 2, 140, 85, 9, 12, 240, List.of(
            new SaveData.TowerSave(TowerType.ATTACKER, 3, 4, 2, true, TargetMode.AUTO_INTRUDERS),
            new SaveData.TowerSave(TowerType.SCANNER, 5, 1, 1, false, TargetMode.MANUAL)));

    private static final String SAMPLE_TEXT = """
            tower-defence-save 1
            waveSet default-v1
            wavesCleared 2
            cash 140
            health 85
            enemiesKilled 9
            alliesSaved 12
            moneyEarned 240
            tower ATTACKER 3 4 2 active AUTO_INTRUDERS
            tower SCANNER 5 1 1 held MANUAL
            """;

    private static void assertCorrupt(final String text) {
        assertThrows(CorruptSaveException.class, () -> SaveFormat.read(text));
    }

    @Test
    void writingGivesTheDocumentedFormat() {
        assertEquals(SAMPLE_TEXT, SaveFormat.write(SAMPLE));
    }

    @Test
    void readingWhatWasWrittenGivesTheSameSave() throws CorruptSaveException {
        assertEquals(SAMPLE, SaveFormat.read(SaveFormat.write(SAMPLE)));
    }

    @Test
    void aSaveWithNoTowersReadsBack() throws CorruptSaveException {
        final SaveData empty = new SaveData("custom", 0, 100, 100, 0, 0, 0, List.of());

        assertEquals(empty, SaveFormat.read(SaveFormat.write(empty)));
    }

    @Test
    void blankLinesCommentsOrderAndWindowsLineEndingsDontMatter() throws CorruptSaveException {
        final String text = "# hand-edited\r\ntower-defence-save 1\r\n\r\ncash 140\r\nwaveSet default-v1\r\n"
                + "tower ATTACKER 3 4 2 active AUTO_INTRUDERS\r\nhealth 85\r\nwavesCleared 2\r\nenemiesKilled 9\r\n"
                + "  alliesSaved   12  \r\nmoneyEarned 240\r\ntower SCANNER 5 1 1 held MANUAL\r\n";

        assertEquals(SAMPLE, SaveFormat.read(text));
    }

    @Test
    void anEmptyTextIsCorrupt() {
        assertCorrupt("");
        assertCorrupt("\n# nothing\n");
    }

    @Test
    void aTextWithTheWrongFirstLineIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT.replace("tower-defence-save 1", "{\"cash\": 140}"));
        assertCorrupt(SAMPLE_TEXT.replace("tower-defence-save 1", "tower-defence-save"));
    }

    @Test
    void aNewerVersionIsRefusedWithAMessageSayingSo() {
        final CorruptSaveException e = assertThrows(CorruptSaveException.class,
                () -> SaveFormat.read(SAMPLE_TEXT.replace("tower-defence-save 1", "tower-defence-save 2")));

        assertTrue(e.getMessage().contains("version 2"));
    }

    @Test
    void anImpossibleVersionIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT.replace("tower-defence-save 1", "tower-defence-save 0"));
    }

    @Test
    void aMissingValueIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT.replace("cash 140\n", ""));
        assertCorrupt(SAMPLE_TEXT.replace("waveSet default-v1\n", ""));
    }

    @Test
    void aRepeatedValueIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT + "cash 1\n");
        assertCorrupt(SAMPLE_TEXT + "waveSet other\n");
    }

    @Test
    void anUnknownLineIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT + "lives 3\n");
    }

    @Test
    void aValueThatIsNotAWholeNumberIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT.replace("cash 140", "cash lots"));
        assertCorrupt(SAMPLE_TEXT.replace("cash 140", "cash 1.5"));
        assertCorrupt(SAMPLE_TEXT.replace("cash 140", "cash 140 dollars"));
    }

    @Test
    void anImpossibleValueIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT.replace("cash 140", "cash -5"));
        assertCorrupt(SAMPLE_TEXT.replace("health 85", "health 0"));
    }

    @Test
    void aBadTowerLineIsCorrupt() {
        assertCorrupt(SAMPLE_TEXT + "tower LASER 1 1 1 active MANUAL\n");
        assertCorrupt(SAMPLE_TEXT + "tower ATTACKER 1 1 1 active\n");
        assertCorrupt(SAMPLE_TEXT + "tower ATTACKER 1 1 1 asleep MANUAL\n");
        assertCorrupt(SAMPLE_TEXT + "tower ATTACKER 1 1 1 active SIDEWAYS\n");
        assertCorrupt(SAMPLE_TEXT + "tower ATTACKER 1 1 " + (Tower.MAX_LEVEL + 1) + " active MANUAL\n");
        assertCorrupt(SAMPLE_TEXT + "tower ATTACKER -1 1 1 active MANUAL\n");
    }

    @Test
    void saveDataRejectsImpossibleValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new SaveData("two words", 0, 0, 1, 0, 0, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SaveData(" ", 0, 0, 1, 0, 0, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SaveData("id", -1, 0, 1, 0, 0, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SaveData("id", 0, 0, 0, 0, 0, 0, List.of()));
        assertThrows(NullPointerException.class,
                () -> new SaveData(null, 0, 0, 1, 0, 0, 0, List.of()));
        assertThrows(NullPointerException.class,
                () -> new SaveData("id", 0, 0, 1, 0, 0, 0, null));
        assertThrows(NullPointerException.class,
                () -> new SaveData.TowerSave(null, 0, 0, 1, true, TargetMode.MANUAL));
        assertThrows(NullPointerException.class,
                () -> new SaveData.TowerSave(TowerType.ATTACKER, 0, 0, 1, true, null));
        assertThrows(IllegalArgumentException.class,
                () -> new SaveData.TowerSave(TowerType.ATTACKER, 0, 0, 0, true, TargetMode.MANUAL));
    }

    @Test
    void saveDataKeepsItsOwnCopyOfTheTowers() {
        final List<SaveData.TowerSave> towers = new java.util.ArrayList<>(SAMPLE.towers());
        final SaveData data = new SaveData("id", 0, 0, 1, 0, 0, 0, towers);

        towers.clear();

        assertEquals(2, data.towers().size());
        assertThrows(UnsupportedOperationException.class, () -> data.towers().clear());
    }

    @Test
    void readAndWriteRejectNull() {
        assertThrows(NullPointerException.class, () -> SaveFormat.write(null));
        assertThrows(NullPointerException.class, () -> SaveFormat.read(null));
    }
}
