package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.settings.SettingsView;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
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
