package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.settings.SettingsView;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Where the settings of each plugin are in the {@code settings} section of a menu file, and where the server's value of
 * a setting comes from. zMenu's settings are at the root of the section, an addon's under the name of its plugin in
 * lower case ({@code Settings#key()}'s namespace).
 */
public final class MenuSettingsSupport {

    private MenuSettingsSupport() {
    }

    /**
     * @return the registered settings service, or null before zMenu registered it
     */
    public static @Nullable SettingsService service() {
        return Bukkit.getServer() == null ? null : Bukkit.getServicesManager().load(SettingsService.class);
    }

    /**
     * @param settings registered settings
     * @return the section of the menu file holding them, {@code ""} for zMenu's
     */
    public static @NotNull String prefix(@NotNull Settings settings) {
        return settings.schema() == ZMenuSettings.SCHEMA ? "" : settings.key().namespace().toLowerCase(Locale.ROOT);
    }

    /**
     * @param service the settings service, or null to read zMenu's settings only
     * @return the settings a menu may change, by the section holding them
     */
    public static @NotNull Map<String, List<Setting<?>>> prefixed(@Nullable SettingsService service) {
        Map<String, List<Setting<?>>> prefixed = new LinkedHashMap<>();
        prefixed.put("", new ArrayList<>(ZMenuSettings.SCHEMA.settings()));
        if (service != null) {
            for (Settings settings : service.all()) {
                if (settings.schema() == ZMenuSettings.SCHEMA) continue;
                prefixed.computeIfAbsent(prefix(settings), key -> new ArrayList<>()).addAll(settings.schema().settings());
            }
        }
        return prefixed;
    }

    /**
     * @return the names of the sections of zMenu's own settings at the root of {@code settings}, such as
     * {@code features} for {@code features.x}; any other section names a plugin
     */
    public static @NotNull Set<String> zMenuSections() {
        return ZMenuSettings.SCHEMA.settings().stream()
                .filter(Setting::isMenuOverridable)
                .map(Setting::path)
                .filter(path -> path.contains("."))
                .map(path -> path.substring(0, path.indexOf('.')))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * @param section the {@code settings} section of a menu file
     * @param service the settings service
     * @return the plugin sections of the menu whose plugin registered no settings yet
     */
    public static @NotNull List<String> missingPlugins(@NotNull ConfigurationSection section, @Nullable SettingsService service) {
        Set<String> known = prefixed(service).keySet();
        Set<String> zMenu = zMenuSections();
        List<String> missing = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            if (section.isConfigurationSection(key) && !zMenu.contains(key) && !known.contains(key)) missing.add(key);
        }
        return missing;
    }

    /**
     * @param section the {@code settings} section of a menu file
     * @param service the settings service, or null to read zMenu's settings only
     * @return the settings of the menu
     * @throws IllegalArgumentException when the section is wrong
     */
    public static @NotNull MenuSettings read(@NotNull ConfigurationSection section, @Nullable SettingsService service) {
        return MenuSettings.read(section, prefixed(service));
    }

    /**
     * The settings a dialog or a Bedrock form may change: the others do nothing there.
     */
    public static final List<Setting<?>> FORM_SETTINGS = List.of(ZMenuSettings.TOAST);

    /**
     * Reads the {@code settings} section of a dialog or a Bedrock form, which only holds {@link #FORM_SETTINGS}: they
     * load with zMenu, before the addons, and the other settings do nothing there.
     *
     * @param configuration the file
     * @return the settings, {@link MenuSettings#EMPTY} without a section
     * @throws IllegalArgumentException when the section is wrong
     */
    public static @NotNull MenuSettings readFormSettings(@NotNull ConfigurationSection configuration) {
        ConfigurationSection section = configuration.getConfigurationSection(MenuSettings.SECTION);
        return section == null ? MenuSettings.EMPTY : MenuSettings.read(section, FORM_SETTINGS);
    }

    /**
     * The click types {@code ALL} means in a file: the {@code all-clicks-type} of its {@code settings} section, else
     * the one of the last of its patterns that changes it, else the server's. Read while the buttons of a menu or a
     * pattern load, before the menu itself exists.
     *
     * @param configuration  a menu or pattern file
     * @param patternManager the patterns, or null to ignore them
     * @return the click types
     */
    public static @NotNull List<ClickType> allClickTypes(@NotNull ConfigurationSection configuration, @Nullable PatternManager patternManager) {
        ConfigurationSection section = configuration.getConfigurationSection(MenuSettings.SECTION);
        if (section != null && section.isSet(ZMenuSettings.ALL_CLICKS_TYPE.path())) {
            SettingResult<List<ClickType>> result = ZMenuSettings.ALL_CLICKS_TYPE.read(section);
            if (result.isSuccess()) return result.value();
        }
        if (patternManager != null) {
            List<String> names = configuration.getStringList("patterns");
            for (int index = names.size() - 1; index >= 0; index--) {
                Optional<List<ClickType>> fromPattern = patternManager.getPattern(names.get(index))
                        .flatMap(pattern -> pattern.settings().get(ZMenuSettings.ALL_CLICKS_TYPE));
                if (fromPattern.isPresent()) return fromPattern.get();
            }
        }
        return Configuration.allClicksType;
    }

    /**
     * @param menuSettings the settings of a menu or a pattern
     * @param settings     the settings of a plugin
     * @return whether the menu or pattern changes one of the plugin's settings
     */
    public static boolean uses(@NotNull MenuSettings menuSettings, @NotNull Settings settings) {
        return menuSettings.overridden().stream().anyMatch(settings.schema()::contains);
    }

    /**
     * @param menus   menus
     * @param setting a setting
     * @return how many of the menus change the setting, by their own section or a pattern
     */
    public static int countOverrides(@NotNull Collection<? extends Menu> menus, @NotNull Setting<?> setting) {
        int count = 0;
        for (Menu menu : menus) {
            if (menu.getEffectiveSettings().get(setting).isPresent()) count++;
        }
        return count;
    }

    /**
     * Writes the settings of a menu, each under the section of its plugin.
     */
    public static void write(@NotNull MenuSettings menuSettings, @NotNull ConfigurationSection section, @Nullable SettingsService service) {
        menuSettings.write(section, setting -> owner(service, setting).map(MenuSettingsSupport::prefix).orElse(""));
    }

    /**
     * @param service the settings service, or null
     * @param setting a setting
     * @return the current values of the plugin declaring the setting: {@code config.yml} for zMenu's
     * @throws IllegalArgumentException when no registered plugin declares the setting
     */
    public static @NotNull SettingsView serverValues(@Nullable SettingsService service, @NotNull Setting<?> setting) {
        if (ZMenuSettings.SCHEMA.contains(setting)) return Configuration.values();
        return owner(service, setting).<SettingsView>map(settings -> settings)
                .orElseThrow(() -> new IllegalArgumentException(setting + " is not declared by a registered settings schema"));
    }

    private static Optional<Settings> owner(@Nullable SettingsService service, @NotNull Setting<?> setting) {
        if (service == null || ZMenuSettings.SCHEMA.contains(setting)) return Optional.empty();
        Collection<Settings> all = service.all();
        for (Settings settings : all) {
            if (settings.schema().contains(setting)) return Optional.of(settings);
        }
        return Optional.empty();
    }
}
