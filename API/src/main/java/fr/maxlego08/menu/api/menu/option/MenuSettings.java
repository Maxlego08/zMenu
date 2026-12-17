package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.SettingsView;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The settings a menu changes for itself, written in the {@code settings} section of its file with the paths of
 * {@code config.yml}; the settings of an addon go in a section named after its plugin, in lower case. Only the settings declared {@link Setting#isMenuOverridable() menu overridable} can be there; a
 * setting the menu does not change keeps the server's value, read when it is used, so a reload of the configuration
 * still applies to the menu.
 * <pre>{@code
 * settings:
 *   close-on-move: false
 *   cooldown-click-milliseconds: 100
 *   myaddon:
 *     max-claims: 3
 * }</pre>
 * Immutable: {@link #with} and {@link #without} return a copy.
 */
public final class MenuSettings {

    /**
     * The section of a menu file holding its settings.
     */
    public static final String SECTION = "settings";

    /**
     * Changes nothing.
     */
    public static final MenuSettings EMPTY = new MenuSettings(Map.of());

    private final Map<Setting<?>, Object> values;

    private MenuSettings(@NotNull Map<Setting<?>, Object> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    /**
     * Reads the settings of a menu from its {@code settings} section.
     *
     * @param section  the {@code settings} section of the menu file
     * @param settings the settings that may be there, at their path, such as {@code ZMenuSettings.SCHEMA.settings()};
     *                 those not menu overridable are ignored
     * @return the settings of the menu
     * @throws IllegalArgumentException when a value cannot be read or is refused, or a key is not a menu overridable
     *                                  setting
     */
    @NotNull
    public static MenuSettings read(@NotNull ConfigurationSection section, @NotNull Collection<? extends Setting<?>> settings) {
        return read(section, Map.of("", settings));
    }

    /**
     * Reads the settings of a menu from its {@code settings} section, where the settings of each group are under a
     * prefix: zMenu's at the root ({@code ""}), an addon's under the name of its plugin.
     *
     * @param section  the {@code settings} section of the menu file
     * @param prefixed the settings that may be there, by the section holding them ({@code ""} for the root); those
     *                 not menu overridable are ignored
     * @return the settings of the menu
     * @throws IllegalArgumentException when a value cannot be read or is refused, a key is not a menu overridable
     *                                  setting, or two settings have the same path
     */
    @NotNull
    public static MenuSettings read(@NotNull ConfigurationSection section, @NotNull Map<String, ? extends Collection<? extends Setting<?>>> prefixed) {
        Map<String, Setting<?>> byPath = new LinkedHashMap<>();
        prefixed.forEach((prefix, settings) -> {
            for (Setting<?> setting : settings) {
                if (!setting.isMenuOverridable()) continue;
                String path = prefix.isEmpty() ? setting.path() : prefix + "." + setting.path();
                Setting<?> previous = byPath.putIfAbsent(path, setting);
                if (previous != null && previous != setting) {
                    throw new IllegalArgumentException(previous + " and " + setting + " both use the path '" + path + "' of " + SECTION);
                }
            }
        });

        List<String> problems = new ArrayList<>();
        Map<Setting<?>, Object> values = new LinkedHashMap<>();
        for (String path : section.getKeys(true)) {
            if (section.isConfigurationSection(path)) continue;
            Setting<?> setting = byPath.get(path);
            if (setting == null) {
                problems.add("'" + path + "' is not a setting a menu can change");
                continue;
            }
            String prefix = path.length() == setting.path().length() ? "" : path.substring(0, path.length() - setting.path().length() - 1);
            ConfigurationSection holder = prefix.isEmpty() ? section : section.getConfigurationSection(prefix);
            SettingResult<?> result = setting.read(holder == null ? section : holder);
            if (result.isSuccess()) {
                values.put(setting, result.value());
            } else {
                problems.add("'" + path + "': " + String.join(", ", result.problemTexts()));
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Invalid " + SECTION + ": " + String.join("; ", problems));
        }
        return values.isEmpty() ? EMPTY : new MenuSettings(values);
    }

    /**
     * Writes the values the menu changes into its {@code settings} section.
     *
     * @param section the {@code settings} section of the menu file
     */
    public void write(@NotNull ConfigurationSection section) {
        this.write(section, setting -> "");
    }

    /**
     * Writes the values the menu changes into its {@code settings} section, each under the prefix of its group.
     *
     * @param section the {@code settings} section of the menu file
     * @param prefix  the section of each setting, {@code ""} for the root, as {@link #read(ConfigurationSection, Map)}
     *                reads it
     */
    @SuppressWarnings("unchecked")
    public void write(@NotNull ConfigurationSection section, @NotNull Function<Setting<?>, String> prefix) {
        this.values.forEach((setting, value) -> {
            String name = prefix.apply(setting);
            ConfigurationSection holder = name.isEmpty() ? section
                    : section.isConfigurationSection(name) ? section.getConfigurationSection(name) : section.createSection(name);
            ((Setting<Object>) setting).write(holder, value);
        });
    }

    /**
     * Sets the menu's value of a setting.
     *
     * @param setting a menu overridable setting
     * @param value   the value of the menu
     * @param <T>     the type of the value
     * @return a copy of these settings with the value
     * @throws IllegalArgumentException when the setting is not menu overridable or refuses the value
     */
    @NotNull
    @Contract(pure = true)
    public <T> MenuSettings with(@NotNull Setting<T> setting, @NotNull T value) {
        Objects.requireNonNull(setting, "setting");
        Objects.requireNonNull(value, "value");
        if (!setting.isMenuOverridable()) throw new IllegalArgumentException(setting + " is not menu overridable");
        SettingResult<T> check = setting.validate(value);
        if (!check.isSuccess()) throw new IllegalArgumentException("Invalid value " + value + " for " + setting + ": " + check.problemTexts());
        Map<Setting<?>, Object> copy = new LinkedHashMap<>(this.values);
        copy.put(setting, value);
        return new MenuSettings(copy);
    }

    /**
     * Merges other settings into these.
     *
     * @param other settings whose values win over these
     * @return a copy of these settings with the values of {@code other} added
     */
    @NotNull
    @Contract(pure = true)
    public MenuSettings withAll(@NotNull MenuSettings other) {
        if (other.isEmpty()) return this;
        if (this.isEmpty()) return other;
        Map<Setting<?>, Object> copy = new LinkedHashMap<>(this.values);
        copy.putAll(other.values);
        return new MenuSettings(copy);
    }

    /**
     * Removes the menu's value of a setting.
     *
     * @param setting a setting
     * @return a copy of these settings keeping the server's value of the setting
     */
    @NotNull
    @Contract(pure = true)
    public MenuSettings without(@NotNull Setting<?> setting) {
        if (!this.values.containsKey(setting)) return this;
        Map<Setting<?>, Object> copy = new LinkedHashMap<>(this.values);
        copy.remove(setting);
        return copy.isEmpty() ? EMPTY : new MenuSettings(copy);
    }

    /**
     * Reads the menu's value of a setting.
     *
     * @param setting a setting
     * @param <T>     the type of the value
     * @return the value of the menu, empty when it keeps the server's
     */
    @NotNull
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(@NotNull Setting<T> setting) {
        return Optional.ofNullable((T) this.values.get(setting));
    }

    /**
     * Reads the value of a setting that applies to the menu.
     *
     * @param setting a setting
     * @param server  the server's values, used when the menu does not change the setting
     * @param <T>     the type of the value
     * @return the value that applies to the menu
     */
    @NotNull
    public <T> T resolve(@NotNull Setting<T> setting, @NotNull SettingsView server) {
        return this.get(setting).orElseGet(() -> server.get(setting));
    }

    /**
     * Reads the value of a zMenu setting that applies to the menu.
     *
     * @param setting a setting of zMenu ({@code ZMenuSettings}); for an addon's, use {@link #resolve(Setting, SettingsView)}
     *                with the addon's {@code Settings}
     * @param <T>     the type of the value
     * @return the value that applies to the menu: its own, else the current value of {@code config.yml}
     */
    @NotNull
    public <T> T resolve(@NotNull Setting<T> setting) {
        return this.resolve(setting, Configuration.values());
    }

    /**
     * Returns the settings the menu changes.
     *
     * @return the settings the menu changes
     */
    @NotNull
    public Set<Setting<?>> overridden() {
        return this.values.keySet();
    }

    /**
     * Tells whether the menu changes no setting.
     *
     * @return true when every setting keeps the server's value
     */
    public boolean isEmpty() {
        return this.values.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MenuSettings settings && this.values.equals(settings.values);
    }

    @Override
    public int hashCode() {
        return this.values.hashCode();
    }

    @Override
    public String toString() {
        return "MenuSettings" + this.values;
    }
}
