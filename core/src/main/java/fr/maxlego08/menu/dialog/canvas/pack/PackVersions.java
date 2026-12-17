package fr.maxlego08.menu.dialog.canvas.pack;

import fr.maxlego08.menu.api.version.MinecraftVersion;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * The client versions the canvas pack supports, from {@code dialog-canvas.resource-pack.versions}.
 *
 * @param min The oldest version, included.
 * @param max The newest version, included.
 */
public record PackVersions(@NotNull String min, @NotNull String max) {

    /**
     * The value of {@code min} meaning the server's version.
     */
    public static final String SERVER = "server";

    /**
     * The value of {@code max} meaning the newest version zMenu knows.
     */
    public static final String NEWEST = "newest";

    private static final String OLDEST_DIALOG_VERSION = "1.21.6";

    /**
     * @param min           The configured oldest version, {@value #SERVER} or empty for the server's version.
     * @param max           The configured newest version, {@value #NEWEST} or empty for the newest known one.
     * @param serverVersion The server's Minecraft version.
     * @return The versions, {@code min} raised to the first version with dialogs and {@code max} raised to
     * {@code min}.
     */
    public static @NotNull PackVersions resolve(@Nullable String min, @Nullable String max, @NotNull String serverVersion) {
        String from = isDefault(min, SERVER) ? serverVersion : min.trim();
        String to = isDefault(max, NEWEST) ? PackFormat.newestKnownVersion() : max.trim();
        if (MinecraftVersion.parse(from).isBefore(MinecraftVersion.parse(OLDEST_DIALOG_VERSION))) from = OLDEST_DIALOG_VERSION;
        if (MinecraftVersion.parse(to).isBefore(MinecraftVersion.parse(from))) to = from;
        return new PackVersions(from, to);
    }

    private static boolean isDefault(@Nullable String value, @NotNull String keyword) {
        return value == null || value.isBlank() || value.trim().toLowerCase(Locale.ROOT).equals(keyword);
    }

    /**
     * @return The versions of the {@link PackFormat} table in the range, one per format, oldest first. Each
     * stands for the versions up to the next one.
     */
    public @NotNull List<String> known() {
        return PackFormat.knownVersions(this.min, this.max);
    }

    /**
     * @param minFormat The format of {@code min}, when known better than by the table (from its client jar).
     * @return The formats of the range.
     */
    public @NotNull PackFormat.Range range(@Nullable PackFormat.Format minFormat) {
        PackFormat.Format from = minFormat == null ? PackFormat.forVersion(this.min) : minFormat;
        PackFormat.Format to = PackFormat.forVersion(this.max);
        return new PackFormat.Range(from, from.compareTo(to) > 0 ? from : to);
    }
}
