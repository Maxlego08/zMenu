package fr.maxlego08.menu.api.settings;

import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The texts editors show for settings: the ones of the schema, unless the server overrides them in zMenu's
 * {@code lang/<language>/settings-texts.yml}. Every editor (the settings dialog, the commands, an addon's own) should read texts here
 * rather than from {@link Setting#label()} so translations apply everywhere.
 * <p>
 * Texts are MiniMessage written by the developer or the server owner.
 */
public interface SettingsTexts {

    /**
     * @param settings registered settings
     * @return the title of the editor
     */
    @NotNull
    String title(@NotNull Settings settings);

    /**
     * @param settings registered settings
     * @param category a category of the schema, or null for the settings without category
     * @return its label
     */
    @NotNull
    String label(@NotNull Settings settings, @Nullable SettingCategory category);

    /**
     * @param settings registered settings
     * @param category a category of the schema, or null for the settings without category
     * @return its description, or null
     */
    @Nullable
    String description(@NotNull Settings settings, @Nullable SettingCategory category);

    /**
     * @param settings registered settings
     * @param setting  a setting of the schema
     * @return its label
     */
    @NotNull
    String label(@NotNull Settings settings, @NotNull Setting<?> setting);

    /**
     * @param settings registered settings
     * @param setting  a setting of the schema
     * @return its description, or null
     */
    @Nullable
    String description(@NotNull Settings settings, @NotNull Setting<?> setting);

    /**
     * @param settings registered settings
     * @param setting  a setting whose type is a {@link ChoiceSettingType}, or a list of one
     * @param choice   one of its choices
     * @return the label of the choice
     */
    @NotNull
    String choice(@NotNull Settings settings, @NotNull Setting<?> setting, @NotNull Object choice);

    /**
     * @param message a message
     * @return the message as text, translated when the server translates its key, its arguments put as they are (for
     * logs and the console)
     */
    @NotNull
    String format(@NotNull SettingMessage message);

    /**
     * @param message a message
     * @param viewer  who reads it, for PlaceholderAPI, or null
     * @return the message, translated when the server translates its key; its arguments are values of the template,
     * shown as written (never read as MiniMessage), the nested messages rendered the same way
     */
    @NotNull
    Component render(@NotNull SettingMessage message, @Nullable Pointered viewer);
}
