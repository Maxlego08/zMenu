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
     * Returns this builder.
     *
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
     * Sets the path of the value in the file.
     *
     * @param path where the value is in the file, with {@code .} between sections; the id by default
     * @return this builder
     * @throws IllegalArgumentException if the path is not made of letters, digits, {@code _} and {@code -} sections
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
     * Sets the default value.
     *
     * @param defaultValue the value used when the file has none; required
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B defaultValue(@NotNull T defaultValue) {
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        return this.self();
    }

    /**
     * Sets the category the setting is grouped under.
     *
     * @param category the category, or null for none
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B category(@Nullable SettingCategory category) {
        this.category = category;
        return this.self();
    }

    /**
     * Sets the label shown by editors.
     *
     * @param label the MiniMessage label; the last part of the id made readable by default
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B label(@NotNull String label) {
        this.label = Objects.requireNonNull(label, "label");
        return this.self();
    }

    /**
     * Sets the description shown by editors.
     *
     * @param description the MiniMessage description shown with the setting, or null for none
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B description(@Nullable String description) {
        this.description = description;
        return this.self();
    }

    /**
     * Sets when a new value takes effect.
     *
     * @param applyMode when a new value takes effect; {@link ApplyMode#LIVE} by default
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B apply(@NotNull ApplyMode applyMode) {
        this.applyMode = Objects.requireNonNull(applyMode, "applyMode");
        return this.self();
    }

    /**
     * Marks the setting as able to harm the server when changed.
     *
     * @return this builder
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
     *
     * @return this builder
     */
    @Contract("-> this")
    @NotNull
    public B menuOverridable() {
        this.menuOverridable = true;
        return this.self();
    }

    /**
     * Sets the permission needed to edit the setting, in addition to its category's.
     *
     * @param permission the permission, or null for none
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B permission(@Nullable String permission) {
        this.permission = permission;
        return this.self();
    }

    /**
     * Adds a validator, run after the ones already added.
     *
     * @param validator the validator
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B validate(@NotNull SettingValidator<? super T> validator) {
        this.validators.add(Objects.requireNonNull(validator, "validator"));
        return this.self();
    }

    /**
     * Sets a presentation hint for editors.
     *
     * @param attribute the hint
     * @param value     its value
     * @param <V>       the type of the hint's value
     * @return this builder
     */
    @Contract("_, _ -> this")
    @NotNull
    public <V> B attribute(@NotNull SettingAttribute<V> attribute, @NotNull V value) {
        this.attributes.put(Objects.requireNonNull(attribute, "attribute"), Objects.requireNonNull(value, "value"));
        return this.self();
    }

    /**
     * Sets when editors show the setting.
     *
     * @param condition when editors show the setting, from the values of the others (pending changes included)
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public B visibleIf(@NotNull Predicate<SettingsView> condition) {
        this.visibleIf = Objects.requireNonNull(condition, "condition");
        return this.self();
    }

    /**
     * Builds the setting; a builder builds only once.
     *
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
