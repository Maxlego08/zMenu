package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The values of every setting of a {@link SettingsSchema} at one moment. Immutable: {@link #with} returns a new
 * snapshot, so a snapshot can be shared between threads and swapped at once.
 */
public final class SettingsSnapshot implements SettingsView {

    private final SettingsSchema schema;
    private final Map<Setting<?>, Object> values;

    SettingsSnapshot(@NotNull SettingsSchema schema, @NotNull Map<Setting<?>, Object> values) {
        this.schema = schema;
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /**
     * Returns the schema.
     *
     * @return the schema of the settings
     */
    @NotNull
    public SettingsSchema schema() {
        return this.schema;
    }

    @Override
    @SuppressWarnings("unchecked")
    public @NotNull <T> T get(@NotNull Setting<T> setting) {
        Object value = this.values.get(setting);
        if (value == null) {
            throw new IllegalArgumentException(setting + " is not in the schema " + this.schema.id());
        }
        return (T) value;
    }

    /**
     * Copies this snapshot with one value changed.
     *
     * @param setting a setting of the schema
     * @param value   its new value
     * @param <T>     the type of the value
     * @return a snapshot with this value, or this one when the value is the same
     */
    @NotNull
    public <T> SettingsSnapshot with(@NotNull Setting<T> setting, @NotNull T value) {
        Objects.requireNonNull(value, "value");
        if (value.equals(this.get(setting))) {
            return this;
        }
        Map<Setting<?>, Object> copy = new LinkedHashMap<>(this.values);
        copy.put(setting, value);
        return new SettingsSnapshot(this.schema, copy);
    }

    /**
     * Compares this snapshot with an earlier one.
     *
     * @param before an earlier snapshot of the same schema
     * @return the settings whose value differs, in the order of the schema
     */
    @NotNull
    public List<SettingChange<?>> changesSince(@NotNull SettingsSnapshot before) {
        if (before.schema != this.schema) {
            throw new IllegalArgumentException("Snapshots of different schemas: " + before.schema.id() + " and " + this.schema.id());
        }
        List<SettingChange<?>> changes = new ArrayList<>();
        for (Setting<?> setting : this.schema.settings()) {
            SettingChange<?> change = change(setting, before, this);
            if (change != null) {
                changes.add(change);
            }
        }
        return changes;
    }

    private static <T> SettingChange<T> change(Setting<T> setting, SettingsSnapshot before, SettingsSnapshot after) {
        T oldValue = before.get(setting);
        T newValue = after.get(setting);
        return oldValue.equals(newValue) ? null : new SettingChange<>(setting, oldValue, newValue);
    }

    /**
     * Returns the values.
     *
     * @return every value, in the order of the schema
     */
    @NotNull
    public Map<Setting<?>, Object> values() {
        return this.values;
    }

    @Override
    public String toString() {
        return "SettingsSnapshot{" + this.schema.id() + "}";
    }
}
