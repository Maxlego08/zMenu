package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * What every builder of {@link Setting} has. The builders of each type add their own options (a range for numbers,
 * labels for booleans…). Created by the factories of {@link Setting}.
 *
 * @param <T> the type of the value
 * @param <B> the builder itself
 */
public abstract class SettingBuilder<T, B extends SettingBuilder<T, B>> {

    private static final Pattern PATH = Pattern.compile("[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)*");

    final String id;
    final SettingType<T> type;
    final List<SettingValidator<? super T>> validators = new ArrayList<>();
    final Map<SettingAttribute<?>, Object> attributes = new LinkedHashMap<>();
    String path;
    T defaultValue;
    SettingCategory category;
    String label;
    String description;
    ApplyMode applyMode = ApplyMode.LIVE;
    boolean sensitive;
    boolean menuOverridable;
    String permission;
    Predicate<SettingsView> visibleIf = values -> true;
    private boolean built;

    SettingBuilder(@NotNull String id, @NotNull SettingType<T> type) {
        Setting.checkId(id);
        this.id = id;
        this.path = id;
        this.type = Objects.requireNonNull(type, "type");
    }

    /**
     * @return this builder, typed as itself
     */
    @NotNull
    protected abstract B self();

    /**
     * Adds what the type-specific options imply (validators, attributes) just before the setting is built.
     */
    protected void complete() {
    }

    /**
     * @param path where the value is in the file, with {@code .} between sections; the id by default
     */
    @Contract("_ -> this")
    @NotNull
    public B path(@NotNull String path) {
        if (!PATH.matcher(Objects.requireNonNull(path, "path")).matches()) {
            throw new IllegalArgumentException("Invalid path '" + path + "' for setting " + this.id);
        }
        this.path = path;
        return this.self();
    }

    /**
     * @param defaultValue the value used when the file has none; required
     */
    @Contract("_ -> this")
    @NotNull
    public B defaultValue(@NotNull T defaultValue) {
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        return this.self();
    }

    @Contract("_ -> this")
    @NotNull
    public B category(@Nullable SettingCategory category) {
        this.category = category;
        return this.self();
    }

    /**
     * @param label the MiniMessage label; the last part of the id made readable by default
     */
    @Contract("_ -> this")
    @NotNull
    public B label(@NotNull String label) {
        this.label = Objects.requireNonNull(label, "label");
        return this.self();
    }

    /**
     * @param description the MiniMessage description shown with the setting
     */
    @Contract("_ -> this")
    @NotNull
    public B description(@Nullable String description) {
        this.description = description;
        return this.self();
    }

    /**
     * @param applyMode when a new value takes effect; {@link ApplyMode#LIVE} by default
     */
    @Contract("_ -> this")
    @NotNull
    public B apply(@NotNull ApplyMode applyMode) {
        this.applyMode = Objects.requireNonNull(applyMode, "applyMode");
        return this.self();
    }

    /**
     * Marks the setting as able to harm the server when changed.
     */
    @Contract("-> this")
    @NotNull
    public B sensitive() {
        this.sensitive = true;
        return this.self();
    }

    /**
     * Lets a menu file change the setting for itself, in its {@code settings} section. The code reading the setting for
     * an open menu reads it with {@code MenuView#setting(Setting)}.
     */
    @Contract("-> this")
    @NotNull
    public B menuOverridable() {
        this.menuOverridable = true;
        return this.self();
    }

    @Contract("_ -> this")
    @NotNull
    public B permission(@Nullable String permission) {
        this.permission = permission;
        return this.self();
    }

    @Contract("_ -> this")
    @NotNull
    public B validate(@NotNull SettingValidator<? super T> validator) {
        this.validators.add(Objects.requireNonNull(validator, "validator"));
        return this.self();
    }

    @Contract("_, _ -> this")
    @NotNull
    public <V> B attribute(@NotNull SettingAttribute<V> attribute, @NotNull V value) {
        this.attributes.put(Objects.requireNonNull(attribute, "attribute"), Objects.requireNonNull(value, "value"));
        return this.self();
    }

    /**
     * @param condition when editors show the setting, from the values of the others (pending changes included)
     */
    @Contract("_ -> this")
    @NotNull
    public B visibleIf(@NotNull Predicate<SettingsView> condition) {
        this.visibleIf = Objects.requireNonNull(condition, "condition");
        return this.self();
    }

    /**
     * @return the setting
     * @throws IllegalStateException when there is no default value, the validators refuse it, or the builder was already
     *                               used
     */
    @NotNull
    public Setting<T> build() {
        if (this.built) {
            throw new IllegalStateException("Setting " + this.id + " is already built");
        }
        this.built = true;
        if (this.defaultValue == null) {
            throw new IllegalStateException("Setting " + this.id + " has no default value");
        }
        this.complete();
        Setting<T> setting = new Setting<>(this);
        SettingResult<T> check = setting.validate(this.defaultValue);
        if (!check.isSuccess()) {
            throw new IllegalStateException("Default value " + this.defaultValue + " of setting " + this.id + " is invalid: " + check.problems());
        }
        return setting;
    }
}
