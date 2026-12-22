package fr.maxlego08.menu.dialog.canvas;

import fr.maxlego08.menu.common.canvas.TextureMetrics;
import fr.maxlego08.menu.dialog.canvas.pack.PackVersions;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The {@code dialog-canvas} section of {@code config.yml}.
 *
 * @param target                The pack target: {@code auto}, or the name of a target.
 * @param autoRebuild           True to run the pack plugin's rebuild command when zMenu's files changed.
 * @param requirePack           When to show the fallback: {@code auto}, {@code true} or {@code false}.
 * @param downloadVanillaAssets True to download the fonts and textures of the vanilla client.
 * @param clickLifetimeSeconds  How long the click areas of an opened canvas keep working.
 * @param standaloneUrl         Where the server owner uploads {@code zmenu-pack.zip}, empty when unused.
 * @param standaloneRequired    True to kick players who decline the standalone pack.
 * @param standalonePrompt      The MiniMessage text shown when the standalone pack is offered.
 * @param focusOutline          Whether a shader in the pack hides the white outline a click draws.
 * @param versionMin            {@code resource-pack.versions.min}: the oldest client version, {@code server} by default.
 * @param versionMax            {@code resource-pack.versions.max}: the newest client version, {@code newest} by default.
 * @param vanillaTextures       {@code resource-pack.vanilla-textures}: how the pack draws textures of the client.
 * @param texturePaths          {@code resource-pack.texture-paths}: glyph references drawn with another texture, such as
 *                              {@code minecraft:item/light} to {@code zmenu:canvas/light}.
 * @param itemIcons             {@code dialog-canvas.item-icons}: how {@code minecraft-item:} icons are drawn.
 * @param widthMarkerAlpha      {@code resource-pack.width-marker-alpha}: the alpha of the pixel marking the width of a
 *                              glyph, 1 to {@link TextureMetrics#MAX_MARKER_ALPHA}.
 */
public record CanvasSettings(@NotNull String target, boolean autoRebuild, @NotNull RequirePack requirePack, boolean downloadVanillaAssets,
                             long clickLifetimeSeconds, @NotNull String standaloneUrl, boolean standaloneRequired, @NotNull String standalonePrompt,
                             @NotNull FocusOutline focusOutline, @NotNull String versionMin, @NotNull String versionMax,
                             @NotNull VanillaTextures vanillaTextures, @NotNull Map<String, String> texturePaths, @NotNull ItemIcons itemIcons,
                             int widthMarkerAlpha) {

    /**
     * {@code dialog-canvas.item-icons}.
     */
    public enum ItemIcons {
        /**
         * Baked from the item's model, as the inventory draws it (blocks in 3D).
         */
        MODEL,
        /**
         * The item's flat texture, {@code minecraft:item/<id>} then {@code minecraft:block/<id>}.
         */
        TEXTURE;

        static @NotNull ItemIcons read(@NotNull ConfigurationSection configuration) {
            String text = configuration.getString("dialog-canvas.item-icons", "model").trim().toUpperCase(Locale.ROOT);
            try {
                return valueOf(text);
            } catch (IllegalArgumentException exception) {
                return MODEL;
            }
        }
    }

    /**
     * {@code dialog-canvas.resource-pack.vanilla-textures}.
     */
    public enum VanillaTextures {
        /**
         * The {@code texture-paths} entry of a texture when there is one, otherwise a copy in the pack.
         */
        AUTO,
        /**
         * The {@code texture-paths} entry when there is one, otherwise the client's own copy, if every client
         * version of the pack has it. A texture missing in a version is copied, and reported.
         */
        REFERENCE,
        /**
         * Always a copy of the server version's texture, {@code texture-paths} ignored.
         */
        COPY;

        static @NotNull VanillaTextures read(@NotNull ConfigurationSection configuration) {
            String text = configuration.getString("dialog-canvas.resource-pack.vanilla-textures", "auto").trim().toUpperCase(Locale.ROOT);
            try {
                return valueOf(text);
            } catch (IllegalArgumentException exception) {
                return AUTO;
            }
        }
    }

    /**
     * @param reference A glyph reference.
     * @return The reference to draw instead, from {@code texture-paths}, or {@code reference} itself.
     */
    public @NotNull String texturePath(@NotNull String reference) {
        if (this.vanillaTextures == VanillaTextures.COPY) return reference;
        return this.texturePaths.getOrDefault(normalize(reference), reference);
    }

    private static @NotNull String normalize(@NotNull String reference) {
        String trimmed = reference.trim();
        return trimmed.indexOf(':') < 0 ? "minecraft:" + trimmed : trimmed;
    }

    static @NotNull Map<String, String> readTexturePaths(@NotNull ConfigurationSection configuration) {
        ConfigurationSection section = configuration.getConfigurationSection("dialog-canvas.resource-pack.texture-paths");
        if (section == null) return Map.of();
        Map<String, String> paths = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            String value = section.getString(key);
            if (value == null || value.isBlank() || key.isBlank()) continue;
            paths.put(normalize(key), value.trim());
        }
        return Map.copyOf(paths);
    }

    /**
     * An alpha the client would draw, or not count in the width of the glyph, is replaced by the default.
     */
    private static int readWidthMarkerAlpha(@NotNull ConfigurationSection configuration) {
        int alpha = configuration.getInt("dialog-canvas.resource-pack.width-marker-alpha", TextureMetrics.DEFAULT_MARKER_ALPHA);
        return alpha >= 1 && alpha <= TextureMetrics.MAX_MARKER_ALPHA ? alpha : TextureMetrics.DEFAULT_MARKER_ALPHA;
    }

    public static final String AUTO = "auto";

    /**
     * @param serverVersion The server's Minecraft version.
     * @return The client versions the pack supports.
     */
    public @NotNull PackVersions versions(@NotNull String serverVersion) {
        return PackVersions.resolve(this.versionMin, this.versionMax, serverVersion);
    }

    /**
     * {@code dialog-canvas.hide-focus-outline}.
     */
    public enum FocusOutline {
        /**
         * The client draws its outline.
         */
        OFF,
        /**
         * A shader hides the outline of canvases.
         */
        ON,
        /**
         * A shader paints what it would hide in red, other white 1 pixel lines in green and other white
         * rectangles in blue, to see why an outline stays.
         */
        DEBUG;

        static @NotNull FocusOutline read(@NotNull ConfigurationSection configuration) {
            return switch (String.valueOf(configuration.get("dialog-canvas.hide-focus-outline", false)).trim().toLowerCase(Locale.ROOT)) {
                case "true" -> ON;
                case "debug" -> DEBUG;
                default -> OFF;
            };
        }
    }

    /**
     * When a player gets the fallback of a canvas instead of the canvas.
     */
    public enum RequirePack {
        /**
         * zMenu sends the pack itself ({@code standalone}): fallback until the pack is reported loaded. A pack
         * plugin, or {@code server.properties}, sends its pack during the configuration phase, where Bukkit
         * reports nothing: fallback only after a pack failure was reported.
         */
        AUTO,
        /**
         * Fallback until a pack is reported loaded.
         */
        TRUE,
        /**
         * Never the fallback.
         */
        FALSE;

        /**
         * @param loaded      True if a pack was reported loaded, false if one was declined or failed, null when
         *                    nothing was reported.
         * @param sentByZMenu True if zMenu sends the pack itself ({@code standalone}).
         * @return True if the player is shown the canvas.
         */
        public boolean showsCanvas(@Nullable Boolean loaded, boolean sentByZMenu) {
            return switch (this) {
                case FALSE -> true;
                case TRUE -> Boolean.TRUE.equals(loaded);
                case AUTO -> sentByZMenu ? Boolean.TRUE.equals(loaded) : !Boolean.FALSE.equals(loaded);
            };
        }

        static @NotNull RequirePack read(@NotNull ConfigurationSection configuration) {
            Object value = configuration.get("dialog-canvas.require-pack", "auto");
            String text = String.valueOf(value).trim().toUpperCase(Locale.ROOT);
            try {
                return valueOf(text);
            } catch (IllegalArgumentException exception) {
                return AUTO;
            }
        }
    }

    /**
     * @param configuration The content of {@code config.yml}.
     * @return The settings, with defaults for missing keys.
     */
    public static @NotNull CanvasSettings read(@NotNull ConfigurationSection configuration) {
        return new CanvasSettings(
                configuration.getString("dialog-canvas.resource-pack.target", AUTO),
                configuration.getBoolean("dialog-canvas.resource-pack.auto-rebuild", false),
                RequirePack.read(configuration),
                configuration.getBoolean("dialog-canvas.download-vanilla-assets", true),
                Math.max(1, configuration.getLong("dialog-canvas.click-lifetime-seconds", 600)),
                configuration.getString("dialog-canvas.resource-pack.standalone.url", ""),
                configuration.getBoolean("dialog-canvas.resource-pack.standalone.required", false),
                configuration.getString("dialog-canvas.resource-pack.standalone.prompt", ""),
                FocusOutline.read(configuration),
                configuration.getString("dialog-canvas.resource-pack.versions.min", PackVersions.SERVER),
                configuration.getString("dialog-canvas.resource-pack.versions.max", PackVersions.NEWEST),
                VanillaTextures.read(configuration),
                readTexturePaths(configuration),
                ItemIcons.read(configuration),
                readWidthMarkerAlpha(configuration)
        );
    }
}
