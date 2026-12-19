package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.CorruptSaveException;
import ca.bcit.comp2522.towerdefence.model.SaveData;
import ca.bcit.comp2522.towerdefence.model.SaveFormat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/**
 * The file the game autosaves to, in {@link SaveFormat}'s text format.
 *
 * <p>The game uses one save file, {@value #FILE_NAME} in a
 * {@value #FOLDER_NAME} folder in the player's home folder
 * ({@link #inHomeFolder()}). Tests give their own path instead, so they
 * never touch the real save.
 *
 * <p>A save is written to a temporary file next to the real one and then
 * moved into place, so a crash while saving leaves the old save whole
 * instead of half written.
 *
 * @author Jake
 * @version 2026
 */
public final class SaveFile {

    /** The folder in the home folder that holds the save. */
    public static final String FOLDER_NAME = ".tower-defence";

    /** The save file's name. */
    public static final String FILE_NAME = "save.txt";

    private static final String TEMP_SUFFIX = ".tmp";

    private final Path path;


    /**
     * Constructs a save file at the given path. Nothing is read or written yet.
     *
     * @param path where the save lives; must not be null
     * @throws NullPointerException if path is null
     */
    public SaveFile(final Path path) {
        this.path = Objects.requireNonNull(path, "path must not be null").toAbsolutePath();
    }


    /**
     * Returns the game's save file, in the player's home folder.
     *
     * @return the save file, never null
     */
    public static SaveFile inHomeFolder() {
        return new SaveFile(Path.of(System.getProperty("user.home"), FOLDER_NAME, FILE_NAME));
    }


    /**
     * Returns where the save lives.
     *
     * @return the save's absolute path, never null
     */
    public Path getPath() {
        return path;
    }


    /**
     * Returns whether there is a save to continue from.
     *
     * @return true if the save file exists
     */
    public boolean exists() {
        return Files.isRegularFile(path);
    }


    /**
     * Writes a save, replacing any save already there, and creates its folder
     * if needed.
     *
     * @param data the save; must not be null
     * @throws IOException          if the save can't be written
     * @throws NullPointerException if data is null
     */
    public void write(final SaveData data) throws IOException {
        Objects.requireNonNull(data, "data must not be null");
        final Path folder = path.getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        final Path temp = path.resolveSibling(path.getFileName() + TEMP_SUFFIX);
        Files.writeString(temp, SaveFormat.write(data), StandardCharsets.UTF_8);
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
    }


    /**
     * Reads the save.
     *
     * @return the save, never null
     * @throws IOException          if there is no save or it can't be read
     * @throws CorruptSaveException if the file is not a save this game can read
     */
    public SaveData read() throws IOException, CorruptSaveException {
        return SaveFormat.read(Files.readString(path, StandardCharsets.UTF_8));
    }


    /**
     * Deletes the save, if there is one.
     *
     * @return true if there is no save afterwards, false if it couldn't be deleted
     */
    public boolean delete() {
        try {
            Files.deleteIfExists(path);
            return true;
        } catch (final IOException e) {
            return false;
        }
    }
}
