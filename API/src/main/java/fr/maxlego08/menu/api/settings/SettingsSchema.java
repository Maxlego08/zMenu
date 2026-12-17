package fr.maxlego08.menu.api.settings;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The settings of one file of a plugin, with their categories, in display order. Built once, immutable.
 * <p>
 * The schema checks the declaration when it is built: ids and paths are unique, no path is inside another one
 * ({@code a} and {@code a.b}), and every category used is added to the schema.
 */
public final class SettingsSchema {

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_-]*");

    private final String id;
    private final String title;
    private final String file;
    private final List<SettingCategory> categories;
    private final List<Setting<?>> settings;
    private final Map<String, Setting<?>> byId;
    private final SettingsSnapshot defaults;

    private SettingsSchema(Builder builder) {
        this.id = builder.id;
        this.title = builder.title == null ? Setting.humanize(builder.id) : builder.title;
        this.file = builder.file;
        this.categories = List.copyOf(builder.categories);
        this.settings = List.copyOf(builder.settings);
        Map<String, Setting<?>> ids = new LinkedHashMap<>();
        Map<Setting<?>, Object> defaultValues = new LinkedHashMap<>();
        for (Setting<?> setting : this.settings) {
            ids.put(setting.id(), setting);
            defaultValues.put(setting, setting.defaultValue());
        }
        this.byId = Map.copyOf(ids);
        this.defaults = new SettingsSnapshot(this, defaultValues);
    }

    /**
     * Starts a schema.
     *
     * @param id the id, lower case letters, digits, {@code _} and {@code -}
     * @return a builder of schema
     */
    @NotNull
    public static Builder builder(@NotNull String id) {
        return new Builder(id);
    }

    /**
     * Returns the id.
     *
     * @return the id, unique for the plugin that registers the schema
     */
    @NotNull
    public String id() {
        return this.id;
    }

    /**
     * Returns the title.
     *
     * @return the MiniMessage title of the editor
     */
    @NotNull
    public String title() {
        return this.title;
    }

    /**
     * Returns the file.
     *
     * @return the file of the settings, relative to the data folder of the plugin
     */
    @NotNull
    public String file() {
        return this.file;
    }

    /**
     * Returns the categories.
     *
     * @return the categories, in display order
     */
    @NotNull
    public List<SettingCategory> categories() {
        return this.categories;
    }

    /**
     * Returns the settings.
     *
     * @return every setting, in display order
     */
    @NotNull
    public List<Setting<?>> settings() {
        return this.settings;
    }

    /**
     * Returns the settings of a category.
     *
     * @param category a category of the schema, or null for the settings without category
     * @return the settings of this category, in display order
     */
    @NotNull
    public List<Setting<?>> settings(@Nullable SettingCategory category) {
        return this.settings.stream().filter(setting -> setting.category() == category).toList();
    }

    /**
     * Finds a setting by id.
     *
     * @param id the id of a setting
     * @return the setting, if the schema has it
     */
    @NotNull
    public Optional<Setting<?>> setting(@NotNull String id) {
        return Optional.ofNullable(this.byId.get(id));
    }

    /**
     * Returns whether a setting belongs to this schema.
     *
     * @param setting a setting
     * @return whether it is one of this schema (same instance)
     */
    public boolean contains(@NotNull Setting<?> setting) {
        return this.byId.get(setting.id()) == setting;
    }

    /**
     * Returns the default values.
     *
     * @return a snapshot holding the default value of every setting
     */
    @NotNull
    public SettingsSnapshot defaults() {
        return this.defaults;
    }

    /**
     * Reads every setting from a file (see {@link Setting#read}).
     *
     * @param section the root of the file
     * @return the values and the problems found
     */
    @NotNull
    public SettingsLoad read(@NotNull ConfigurationSection section) {
        Map<Setting<?>, Object> values = new LinkedHashMap<>();
        List<SettingProblem> problems = new ArrayList<>();
        for (Setting<?> setting : this.settings) {
            SettingResult<?> result = setting.read(section);
            values.put(setting, result.value());
            for (SettingMessage problem : result.problems()) {
                problems.add(new SettingProblem(setting, problem));
            }
        }
        return new SettingsLoad(new SettingsSnapshot(this, values), problems);
    }

    /**
     * Writes some settings into a file, leaving every other key and comment as it is.
     *
     * @param section  the root of the file
     * @param snapshot the values, of this schema
     * @param settings the settings to write
     */
    public void write(@NotNull ConfigurationSection section, @NotNull SettingsSnapshot snapshot, @NotNull Collection<? extends Setting<?>> settings) {
        if (snapshot.schema() != this) {
            throw new IllegalArgumentException("The snapshot is of the schema " + snapshot.schema().id() + ", not " + this.id);
        }
        for (Setting<?> setting : settings) {
            if (!this.contains(setting)) {
                throw new IllegalArgumentException(setting + " is not in the schema " + this.id);
            }
            writeOne(section, snapshot, setting);
        }
    }

    /**
     * Writes every setting into a file.
     *
     * @param section  the root of the file
     * @param snapshot the values, of this schema
     */
    public void writeAll(@NotNull ConfigurationSection section, @NotNull SettingsSnapshot snapshot) {
        this.write(section, snapshot, this.settings);
    }

    private static <T> void writeOne(ConfigurationSection section, SettingsSnapshot snapshot, Setting<T> setting) {
        setting.write(section, snapshot.get(setting));
    }

    @Override
    public String toString() {
        return "SettingsSchema{" + this.id + "}";
    }

    /**
     * Builds a {@link SettingsSchema}.
     */
    public static final class Builder {

        private final String id;
        private final List<SettingCategory> categories = new ArrayList<>();
        private final List<Setting<?>> settings = new ArrayList<>();
        private String title;
        private String file = "config.yml";

        private Builder(String id) {
            if (!ID.matcher(Objects.requireNonNull(id, "id")).matches()) {
                throw new IllegalArgumentException("Invalid schema id '" + id + "', expected " + ID.pattern());
            }
            this.id = id;
        }

        /**
         * Sets the title of the editor.
         *
         * @param title the MiniMessage title of the editor; the id made readable by default
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder title(@NotNull String title) {
            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        /**
         * Sets the file of the settings.
         *
         * @param file the file of the settings, relative to the data folder of the plugin; {@code config.yml} by default
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder file(@NotNull String file) {
            this.file = Objects.requireNonNull(file, "file");
            return this;
        }

        /**
         * Adds categories, in display order.
         *
         * @param categories the categories
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder categories(@NotNull SettingCategory... categories) {
            this.categories.addAll(List.of(categories));
            return this;
        }

        /**
         * Adds settings, in display order.
         *
         * @param settings the settings
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder settings(@NotNull Setting<?>... settings) {
            this.settings.addAll(List.of(settings));
            return this;
        }

        /**
         * Adds settings, in display order.
         *
         * @param settings the settings
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder settings(@NotNull Collection<? extends Setting<?>> settings) {
            this.settings.addAll(settings);
            return this;
        }

        /**
         * Builds the schema.
         *
         * @return the schema
         * @throws IllegalArgumentException when two categories or settings share an id, two settings share a path, a
         *                                  path is inside another one, or a setting's category is not in the schema
         */
        @NotNull
        public SettingsSchema build() {
            Map<String, SettingCategory> categoryIds = new HashMap<>();
            for (SettingCategory category : this.categories) {
                if (categoryIds.putIfAbsent(category.id(), category) != null) {
                    throw new IllegalArgumentException("Two categories with the id '" + category.id() + "' in the schema " + this.id);
                }
            }
            Map<String, Setting<?>> ids = new HashMap<>();
            Map<String, Setting<?>> paths = new HashMap<>();
            for (Setting<?> setting : this.settings) {
                if (ids.putIfAbsent(setting.id(), setting) != null) {
                    throw new IllegalArgumentException("Two settings with the id '" + setting.id() + "' in the schema " + this.id);
                }
                Setting<?> samePath = paths.putIfAbsent(setting.path(), setting);
                if (samePath != null) {
                    throw new IllegalArgumentException("Settings " + samePath.id() + " and " + setting.id() + " share the path '" + setting.path() + "'");
                }
                SettingCategory category = setting.category();
                if (category != null && categoryIds.get(category.id()) != category) {
                    throw new IllegalArgumentException("The category '" + category.id() + "' of " + setting.id() + " is not in the schema " + this.id);
                }
            }
            for (String path : paths.keySet()) {
                int dot = path.lastIndexOf('.');
                while (dot > 0) {
                    String parent = path.substring(0, dot);
                    Setting<?> parentSetting = paths.get(parent);
                    if (parentSetting != null) {
                        throw new IllegalArgumentException("The path '" + path + "' of " + paths.get(path).id() + " is inside the value of " + parentSetting.id());
                    }
                    dot = parent.lastIndexOf('.');
                }
            }
            return new SettingsSchema(this);
        }
    }
}
