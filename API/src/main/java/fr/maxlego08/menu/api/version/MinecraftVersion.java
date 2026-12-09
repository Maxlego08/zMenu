package fr.maxlego08.menu.api.version;

import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * A Minecraft version, {@code major.minor.patch}, such as {@code 1.21.4}.
 */
public final class MinecraftVersion implements Comparable<MinecraftVersion> {
    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");
    private static final Map<String, MinecraftVersion> PARSE_CACHE = new ConcurrentHashMap<>();
    private static final Pattern NUMERIC = Pattern.compile("\\d+");

    private static MinecraftVersion currentVersion;

    private final int major;
    private final int minor;
    private final int patch;

    private MinecraftVersion(int major, int minor, int patch) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    /**
     * Returns the version of the server, read once from Bukkit.
     *
     * @return the server version
     */
    public static MinecraftVersion getCurrentVersion() {
        if (currentVersion == null) {
            currentVersion = parse(Bukkit.getBukkitVersion());
        }
        return currentVersion;
    }

    /**
     * Tells whether the server runs at least a version.
     *
     * @param version the version, such as {@code 1.21.4}
     * @return true when the server version is the same or newer
     */
    public static boolean isServerAtLeast(@NotNull String version) {
        return getCurrentVersion().isAtLeast(parse(version));
    }

    /**
     * Reads a version such as {@code 1.21.4-R0.1-SNAPSHOT}: what follows the first {@code -} is ignored, and missing
     * numbers are 0. Results are cached.
     *
     * @param rawVersion the version text, may be null
     * @return the version, {@code 0.0.0} for a null, blank or unreadable text
     */
    @NotNull
    public static MinecraftVersion parse(@Nullable String rawVersion) {
        if (rawVersion == null || rawVersion.isBlank()) {
            return new MinecraftVersion(0, 0, 0);
        }
        return PARSE_CACHE.computeIfAbsent(rawVersion, raw -> {
            String clean = raw.contains("-") ? raw.substring(0, raw.indexOf('-')) : raw;
            String[] parts = clean.split("\\.");

            int[] numbers = new int[3];
            int index = 0;

            for (String part : parts) {
                if (index >= 3) break;
                if (!NUMERIC.matcher(part).matches()) {
                    break;
                }
                try {
                    numbers[index] = Integer.parseInt(part);
                    index++;
                } catch (NumberFormatException e) {
                    LOGGER.warn("Could not parse numeric segment '" + part + "' in Minecraft value '" + raw + "'. (" + e.getMessage() + ")");
                    break;
                }
            }

            if (index == 0) {
                LOGGER.warn("Could not parse Minecraft value '" + raw + "'. Version-gated classes will be skipped.");
            }

            return new MinecraftVersion(numbers[0], numbers[1], numbers[2]);
        });
    }

    /**
     * Returns {@code true} if this value is greater than or equal to {@code other}.
     *
     * @param other the other version
     * @return true when this version is the same or newer
     */
    public boolean isAtLeast(MinecraftVersion other) {
        return this.compareTo(other) >= 0;
    }

    /**
     * Returns {@code true} if this value is less than or equal to {@code other}.
     *
     * @param other the other version
     * @return true when this version is the same or older
     */
    public boolean isAtMost(MinecraftVersion other) {
        return this.compareTo(other) <= 0;
    }

    /**
     * Tells whether this version is older than another.
     *
     * @param other the other version
     * @return true when older
     */
    public boolean isBefore(MinecraftVersion other) {
        return this.compareTo(other) < 0;
    }

    /**
     * Tells whether this version is newer than another.
     *
     * @param other the other version
     * @return true when newer
     */
    public boolean isAfter(MinecraftVersion other) {
        return this.compareTo(other) > 0;
    }

    /**
     * Returns the major number, {@code 1} in {@code 1.21.4}.
     *
     * @return the major number
     */
    public int getMajor() {
        return this.major;
    }

    /**
     * Returns the minor number, {@code 21} in {@code 1.21.4}.
     *
     * @return the minor number
     */
    public int getMinor() {
        return this.minor;
    }

    /**
     * Returns the patch number, {@code 4} in {@code 1.21.4}.
     *
     * @return the patch number
     */
    public int getPatch() {
        return this.patch;
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        if (this.major != other.major) {
            return Integer.compare(this.major, other.major);
        }
        if (this.minor != other.minor) {
            return Integer.compare(this.minor, other.minor);
        }
        return Integer.compare(this.patch, other.patch);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof MinecraftVersion other)) return false;
        return this.major == other.major && this.minor == other.minor && this.patch == other.patch;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * this.major + this.minor) + this.patch;
    }

    @Override
    public String toString() {
        return this.major + "." + this.minor + (this.patch != 0 ? "." + this.patch : "");
    }
}