package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.CorruptSaveException;
import ca.bcit.comp2522.towerdefence.model.SaveData;
import ca.bcit.comp2522.towerdefence.model.TargetMode;
import ca.bcit.comp2522.towerdefence.model.TowerType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link SaveFile}, using a temporary folder instead of the real save.
 *
 * @author Jake
 * @version 2026
 */
class SaveFileTest {

    private static final SaveData SAMPLE = new SaveData("default-v1", 1, 120, 90, 2, 3, 60,
            List.of(new SaveData.TowerSave(TowerType.ATTACKER, 2, 1, 1, true, TargetMode.MANUAL)));

    @TempDir
    private Path folder;

    private SaveFile file() {
        return new SaveFile(folder.resolve("nested").resolve(SaveFile.FILE_NAME));
    }

    @Test
    void aNewSaveFileDoesNotExist() {
        assertFalse(file().exists());
    }

    @Test
    void writingCreatesTheFolderAndReadingGivesTheSaveBack() throws IOException, CorruptSaveException {
        final SaveFile file = file();

        file.write(SAMPLE);

        assertTrue(file.exists());
        assertEquals(SAMPLE, file.read());
    }

    @Test
    void writingAgainReplacesTheSaveAndLeavesNoTemporaryFile() throws IOException, CorruptSaveException {
        final SaveFile file = file();
        file.write(SAMPLE);
        final SaveData later = new SaveData("default-v1", 2, 10, 50, 4, 5, 90, List.of());

        file.write(later);

        assertEquals(later, file.read());
        try (var files = Files.list(file.getPath().getParent())) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void deletingRemovesTheSaveAndIsHarmlessWithNoSave() throws IOException {
        final SaveFile file = file();
        file.write(SAMPLE);

        assertTrue(file.delete());
        assertFalse(file.exists());
        assertTrue(file.delete());
    }

    @Test
    void readingADamagedFileThrowsCorruptSaveException() throws IOException {
        final SaveFile file = file();
        Files.createDirectories(file.getPath().getParent());
        Files.writeString(file.getPath(), "not a save");

        assertThrows(CorruptSaveException.class, file::read);
    }

    @Test
    void readingWithNoSaveThrowsIoException() {
        assertThrows(IOException.class, () -> file().read());
    }

    @Test
    void theHomeFolderSaveLivesInItsOwnFolderInTheHomeFolder() {
        final Path path = SaveFile.inHomeFolder().getPath();

        assertEquals(SaveFile.FILE_NAME, path.getFileName().toString());
        assertEquals(SaveFile.FOLDER_NAME, path.getParent().getFileName().toString());
        assertEquals(Path.of(System.getProperty("user.home")).toAbsolutePath(), path.getParent().getParent());
    }

    @Test
    void nullsAreRejected() {
        assertThrows(NullPointerException.class, () -> new SaveFile(null));
        assertThrows(NullPointerException.class, () -> file().write(null));
    }
}
