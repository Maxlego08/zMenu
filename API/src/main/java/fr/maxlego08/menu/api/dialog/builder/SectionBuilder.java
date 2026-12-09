package fr.maxlego08.menu.api.dialog.builder;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes a YAML section, key by key, in the order the keys are set. zMenu loads it with the same loaders as a file:
 * same keys, same validation, and nothing is lost when it is saved.
 * <p>
 * Every builder has {@link #set(String, Object)} for a key without a typed method. A value may be another builder
 * (written as a section), a list or a map.
 *
 * @param <B> the builder type
 * @since 1.2.0.0
 */
public abstract class SectionBuilder<B extends SectionBuilder<B>> {

    private final Map<String, Object> values = new LinkedHashMap<>();

    /**
     * Returns this builder as its own type, for chained calls.
     *
     * @return this builder
     */
    @SuppressWarnings("unchecked")
    protected final @NotNull B self() {
        return (B) this;
    }

    /**
     * Sets a key; a null value removes it.
     *
     * @param path  the key, with dots for sub sections ({@code fallback-inventory.name})
     * @param value the value: a text, a number, a boolean, a list, a map or a builder
     * @return this builder
     */
    public @NotNull B set(@NotNull String path, @Nullable Object value) {
        if (value == null) this.values.remove(path);
        else this.values.put(path, value);
        return this.self();
    }

    /**
     * Reads a key.
     *
     * @param path a key
     * @return the value set for it, or null
     */
    public @Nullable Object get(@NotNull String path) {
        return this.values.get(path);
    }

    /**
     * Writes the keys into a section.
     *
     * @param section the section
     */
    public void writeTo(@NotNull ConfigurationSection section) {
        this.values.forEach((path, value) -> write(section, path, value));
    }

    private static void write(@NotNull ConfigurationSection section, @NotNull String path, @NotNull Object value) {
        if (value instanceof SectionBuilder<?> builder) {
            builder.writeTo(section.createSection(path));
        } else if (value instanceof Map<?, ?> map) {
            section.createSection(path, (Map<?, ?>) plain(map));
        } else {
            section.set(path, plain(value));
        }
    }

    private static @NotNull Object plain(@NotNull Object value) {
        if (value instanceof SectionBuilder<?> builder) return builder.toMap();
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>(list.size());
            for (Object element : list) copy.add(element == null ? "" : plain(element));
            return copy;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> copy = new LinkedHashMap<>();
            map.forEach((key, element) -> {
                if (element != null) copy.put(String.valueOf(key), plain(element));
            });
            return copy;
        }
        return value;
    }

    /**
     * Converts the keys to maps.
     *
     * @return the keys as nested maps, for a builder inside a list
     */
    public @NotNull Map<String, Object> toMap() {
        YamlConfiguration configuration = this.toSection();
        return toMap(configuration);
    }

    private static @NotNull Map<String, Object> toMap(@NotNull ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            map.put(key, value instanceof ConfigurationSection child ? toMap(child) : value);
        }
        return map;
    }

    /**
     * Writes the keys into a new YAML document.
     *
     * @return a new YAML document holding the keys
     */
    public @NotNull YamlConfiguration toSection() {
        YamlConfiguration configuration = new YamlConfiguration();
        this.writeTo(configuration);
        return configuration;
    }

    /**
     * Converts the keys to YAML text.
     *
     * @return the keys as YAML text, as a file would hold them
     */
    public @NotNull String toYaml() {
        return this.toSection().saveToString();
    }
}
