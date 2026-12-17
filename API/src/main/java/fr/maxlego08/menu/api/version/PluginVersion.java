package fr.maxlego08.menu.api.version;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The version of a plugin, as a list of numbers compared one by one; used by {@code @RequiresPlugin}.
 */
public final class PluginVersion implements Comparable<PluginVersion> {
    private static final Map<String, PluginVersion> PARSE_CACHE = new ConcurrentHashMap<>();

    private final int[] segments;

    private PluginVersion(int[] segments) {
        this.segments = segments;
    }

    /**
     * Reads a plugin version such as {@code 1.2.0.0-SNAPSHOT}: what follows the first {@code -} is ignored and the
     * non-digits of each segment are removed. A missing segment counts as {@code 0}, so {@code 2.0} is the same as
     * {@code 2.0.0}, and {@code 0.9.5} is older than {@code 1.0}. Results are cached.
     *
     * @param rawVersion the version text, may be null
     * @return the version, {@code 0} for a null or blank text
     */
    @NotNull
    public static PluginVersion parse(@Nullable String rawVersion) {
        if (rawVersion == null || rawVersion.isBlank()) {
            return new PluginVersion(new int[]{0});
        }
        return PARSE_CACHE.computeIfAbsent(rawVersion, raw -> {
            String clean = raw.contains("-") ? raw.substring(0, raw.indexOf('-')) : raw;
            String[] parts = clean.split("\\.");
            int[] segments = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i].replaceAll("[^0-9]", "");
                try {
                    segments[i] = part.isEmpty() ? 0 : Integer.parseInt(part);
                } catch (NumberFormatException e) {
                    segments[i] = 0;
                }
            }
            return new PluginVersion(segments);
        });
    }

    @Override
    public int compareTo(@NotNull PluginVersion other) {
        int length = Math.max(this.segments.length, other.segments.length);
        for (int i = 0; i < length; i++) {
            int compared = Integer.compare(this.segment(i), other.segment(i));
            if (compared != 0) return compared;
        }
        return 0;
    }

    private int segment(int index) {
        return index < this.segments.length ? this.segments[index] : 0;
    }

    private int[] withoutTrailingZeros() {
        int length = this.segments.length;
        while (length > 0 && this.segments[length - 1] == 0) length--;
        return length == this.segments.length ? this.segments : Arrays.copyOf(this.segments, length);
    }

    /**
     * Tells whether this version is newer than another.
     *
     * @param other the other version
     * @return true when newer
     */
    public boolean isNewerThan(@NotNull PluginVersion other) { return this.compareTo(other) > 0; }
    /**
     * Tells whether this version is older than another.
     *
     * @param other the other version
     * @return true when older
     */
    public boolean isOlderThan(@NotNull PluginVersion other) { return this.compareTo(other) < 0; }
    /**
     * Tells whether this version is the same as another.
     *
     * @param other the other version
     * @return true when the same
     */
    public boolean isSameAs(@NotNull PluginVersion other) { return this.compareTo(other) == 0; }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PluginVersion other)) return false;
        return Arrays.equals(this.withoutTrailingZeros(), other.withoutTrailingZeros());
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(this.withoutTrailingZeros());
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < this.segments.length; i++) {
            if (i > 0) builder.append('.');
            builder.append(this.segments[i]);
        }
        return builder.toString();
    }
}