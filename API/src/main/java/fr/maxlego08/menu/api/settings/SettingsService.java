package fr.maxlego08.menu.api.settings;

import net.kyori.adventure.key.Key;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Registers the {@link SettingsSchema}s of plugins and gives their live {@link Settings}. Registered as a Bukkit
 * service; the settings of a plugin are in {@link fr.maxlego08.menu.api.registry.Registries#SETTINGS} and removed
 * when it disables.
 * <p>
 * Permissions, for a player (the console and plugin code may change everything):
 * <ul>
 *     <li>{@code <base>} to see and change the settings, where {@code <base>} is {@link #permission(Settings)},
 *     such as {@code zmenu.settings.zmenu.zmenu};</li>
 *     <li>{@code <base>.<category id>} for the settings of a category;</li>
 *     <li>the {@link Setting#permission()} of a setting, when it has one;</li>
 *     <li>{@code <base>.sensitive} for a {@link Setting#isSensitive() sensitive} setting, which in addition the server
 *     must allow players to change ({@link #allowsSensitiveInGame()}).</li>
 * </ul>
 */
public interface SettingsService {

    /**
     * Registers the settings of a plugin and reads them from {@link SettingsSchema#file()} in its data folder. When the
     * file does not exist and the plugin jar has one, it is copied first; the jar's file also gives the values the
     * file lacks. Problems found are logged.
     *
     * @param plugin the owner
     * @param schema the declaration
     * @return the live settings
     * @throws IllegalArgumentException when the plugin already registered a schema of this id
     */
    @NotNull
    Settings register(@NotNull Plugin plugin, @NotNull SettingsSchema schema);

    /**
     * Finds registered settings by key.
     *
     * @param key {@code <plugin>:<schema id>}
     * @return the settings, if registered
     */
    @NotNull
    Optional<Settings> get(@NotNull Key key);

    /**
     * Finds registered settings by plugin and schema id.
     *
     * @param plugin   the owner
     * @param schemaId the id of the schema
     * @return the settings, if registered
     */
    @NotNull
    Optional<Settings> get(@NotNull Plugin plugin, @NotNull String schemaId);

    /**
     * Returns the registered settings.
     *
     * @return every registered settings
     */
    @NotNull
    List<Settings> all();

    /**
     * Returns the permission needed to see and edit settings, before category and setting permissions.
     *
     * @param settings registered settings
     * @return the base permission of these settings
     */
    @NotNull
    String permission(@NotNull Settings settings);

    /**
     * Checks whether a sender may see part of the settings.
     *
     * @param sender   who wants to see the settings
     * @param settings the settings
     * @param category a category of the schema, or null for the settings without one
     * @return whether the sender may see (and edit, setting permissions aside) this part of the settings
     */
    boolean canView(@NotNull CommandSender sender, @NotNull Settings settings, @Nullable SettingCategory category);

    /**
     * Checks whether a sender may change a setting.
     *
     * @param sender   who wants to change the setting
     * @param settings the settings
     * @param setting  a setting of the schema
     * @return whether the sender may change it
     */
    boolean canEdit(@NotNull CommandSender sender, @NotNull Settings settings, @NotNull Setting<?> setting);

    /**
     * Opens the settings editor, the dialog of {@code /zm settings}, for a player. When it cannot open (the server or
     * the client has no dialogs, or the player may see none of these settings) the player is told why.
     * <p>
     * Only {@link #permission(Settings)} or the permission of a category is checked, not the permission of the
     * {@code /zm settings} command: a plugin can open the editor from its own command. Call it on the thread of the
     * player.
     *
     * @param player   the player
     * @param settings the settings to edit
     * @param category the category to open, or null for the home page
     * @return whether the editor opened
     */
    boolean openEditor(@NotNull Player player, @NotNull Settings settings, @Nullable SettingCategory category);

    /**
     * Returns whether sensitive settings can be changed in game.
     *
     * @return whether players with the permission may change sensitive settings; the console always may
     */
    boolean allowsSensitiveInGame();

    /**
     * Returns the texts of the settings.
     *
     * @return the texts of the settings, with the server's translations
     */
    @NotNull
    SettingsTexts texts();
}
