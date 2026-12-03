package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.api.settings.SettingsSnapshot;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/**
 * The file of a {@link SettingsSchema}. Keeps the file as it was last read or written, writes only the settings it is
 * given into it (other keys and comments stay), and refuses to write when the file changed on disk since, so an edit
 * made by hand is never overwritten.
 */
public final class SettingsFileStore {

    private static final String ABSENT = "absent";

    private final File file;
    private final YamlConfiguration defaults;
    private YamlConfiguration configuration;
    private String fingerprint;
    private boolean broken;

    /**
     * @param file     the file
     * @param defaults the values the file lacks (the plugin jar's copy), or null
     */
    public SettingsFileStore(@NotNull File file, @Nullable YamlConfiguration defaults) {
        this.file = file;
        this.defaults = defaults;
    }

    @NotNull
    public File file() {
        return this.file;
    }

    /**
     * Reads the file. A missing file reads as empty; a file that is not valid YAML is kept as it is and refuses every
     * write until it is fixed and read again.
     *
     * @return the file, with the defaults
     * @throws InvalidConfigurationException when the file is not valid YAML
     * @throws IOException                   when the file cannot be read
     */
    @NotNull
    public synchronized YamlConfiguration load() throws IOException, InvalidConfigurationException {
        byte[] bytes = this.file.exists() ? Files.readAllBytes(this.file.toPath()) : null;
        YamlConfiguration loaded = new YamlConfiguration();
        try {
            loaded.loadFromString(bytes == null ? "" : new String(bytes, StandardCharsets.UTF_8));
        } catch (InvalidConfigurationException exception) {
            this.broken = true;
            this.fingerprint = fingerprint(bytes);
            throw exception;
        }
        if (this.defaults != null) {
            loaded.setDefaults(this.defaults);
        }
        this.configuration = loaded;
        this.fingerprint = fingerprint(bytes);
        this.broken = false;
        return loaded;
    }

    /**
     * Writes some settings into the file, through a temporary file moved in place.
     *
     * @param schema   the schema of the settings
     * @param snapshot the values
     * @param settings the settings to write
     * @throws SettingsConflictException when the file changed on disk since it was last read or written, or could not
     *                                   be read
     * @throws IOException               when the file cannot be written
     */
    public synchronized void save(@NotNull SettingsSchema schema, @NotNull SettingsSnapshot snapshot, @NotNull Collection<? extends Setting<?>> settings)
            throws IOException, SettingsConflictException {
        if (this.broken || this.configuration == null) {
            throw new SettingsConflictException(SettingMessages.message(SettingMessages.COMMIT_FILE_UNREADABLE, "file", this.file.getName()));
        }
        if (!this.fingerprint.equals(this.fingerprintOnDisk())) {
            throw new SettingsConflictException(SettingMessages.message(SettingMessages.COMMIT_FILE_CHANGED, "file", this.file.getName()));
        }
        YamlConfiguration copy = new YamlConfiguration();
        try {
            copy.loadFromString(this.configuration.saveToString());
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Cannot copy " + this.file.getName(), exception);
        }
        Set<String> existing = copy.getKeys(true);
        schema.write(copy, snapshot, settings);
        this.copyDefaultComments(copy, existing);
        byte[] bytes = copy.saveToString().getBytes(StandardCharsets.UTF_8);
        this.write(bytes);
        if (this.defaults != null) {
            copy.setDefaults(this.defaults);
        }
        this.configuration = copy;
        this.fingerprint = fingerprint(bytes);
    }

    /**
     * Gives the keys the write added to the file the comments they have in the defaults, so a setting written back
     * after it was removed from the file comes back with its explanation.
     */
    private void copyDefaultComments(YamlConfiguration copy, Set<String> existing) {
        if (this.defaults == null) {
            return;
        }
        for (String path : copy.getKeys(true)) {
            if (existing.contains(path) || !this.defaults.contains(path, true)) {
                continue;
            }
            List<String> comments = this.defaults.getComments(path);
            if (!comments.isEmpty()) {
                copy.setComments(path, comments);
            }
            List<String> inline = this.defaults.getInlineComments(path);
            if (!inline.isEmpty()) {
                copy.setInlineComments(path, inline);
            }
        }
    }

    private void write(byte[] bytes) throws IOException {
        Path target = this.file.toPath().toAbsolutePath();
        Path folder = target.getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        Path temporary = Files.createTempFile(folder, this.file.getName(), ".tmp");
        try {
            Files.write(temporary, bytes);
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private String fingerprintOnDisk() throws IOException {
        return fingerprint(this.file.exists() ? Files.readAllBytes(this.file.toPath()) : null);
    }

    private static String fingerprint(byte[] bytes) {
        if (bytes == null) {
            return ABSENT;
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
