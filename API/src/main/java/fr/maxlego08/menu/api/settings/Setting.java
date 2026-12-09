package fr.maxlego08.menu.api.settings;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * One option of a plugin, declared once: its key, its place in the file, its type, its default value, how it is checked
 * and how it is shown. Reading, writing, validating and editing the option all come from this declaration.
 * <p>
 * Settings are immutable and meant to be {@code static final} constants, compared by identity, and grouped in a
 * {@link SettingsSchema}:
 * <pre>{@code
 * public static final Setting<Integer> SAVE_INTERVAL = Setting.integer("seconds-save-player-data")
 *         .category(GENERAL)
 *         .defaultValue(600)
 *         .range(60, 3600).step(5)
 *         .apply(ApplyMode.RELOAD)
 *         .build();
 * }</pre>
 *
 * @param <T> the type of the value
 */
public final class Setting<T> {

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_.-]*");

    private final String id;
    private final String path;
    private final SettingType<T> type;
    private final T defaultValue;
    private final SettingCategory category;
    private final String label;
    private final String description;
    private final ApplyMode applyMode;
    private final boolean sensitive;
    private final boolean menuOverridable;
    private final String permission;
    private final List<SettingValidator<? super T>> validators;
    private final Map<SettingAttribute<?>, Object> attributes;
    private final Predicate<SettingsView> visibleIf;

    Setting(@NotNull SettingBuilder<T, ?> builder) {
        this.id = builder.id;
        this.path = builder.path;
        this.type = builder.type;
        this.defaultValue = builder.defaultValue;
        this.category = builder.category;
        this.label = builder.label == null ? humanize(builder.id) : builder.label;
        this.description = builder.description;
        this.applyMode = builder.applyMode;
        this.sensitive = builder.sensitive;
        this.menuOverridable = builder.menuOverridable;
        this.permission = builder.permission;
        this.validators = List.copyOf(builder.validators);
        this.attributes = Collections.unmodifiableMap(new LinkedHashMap<>(builder.attributes));
        this.visibleIf = builder.visibleIf;
    }

    /**
     * Starts a boolean setting.
     *
     * @param id the id, also the default path in the file
     * @return a builder of boolean setting
     */
    @NotNull
    public static BooleanSettingBuilder bool(@NotNull String id) {
        return new BooleanSettingBuilder(id);
    }

    /**
     * Starts an {@code int} setting.
     *
     * @param id the id, also the default path in the file
     * @return a builder of {@code int} setting
     */
    @NotNull
    public static NumberSettingBuilder<Integer> integer(@NotNull String id) {
        return new NumberSettingBuilder<>(id, SettingTypes.INTEGER);
    }

    /**
     * Starts a {@code long} setting.
     *
     * @param id the id, also the default path in the file
     * @return a builder of {@code long} setting
     */
    @NotNull
    public static NumberSettingBuilder<Long> longNumber(@NotNull String id) {
        return new NumberSettingBuilder<>(id, SettingTypes.LONG);
    }

    /**
     * Starts a {@code double} setting.
     *
     * @param id the id, also the default path in the file
     * @return a builder of {@code double} setting
     */
    @NotNull
    public static NumberSettingBuilder<Double> decimal(@NotNull String id) {
        return new NumberSettingBuilder<>(id, SettingTypes.DOUBLE);
    }

    /**
     * Starts a text setting.
     *
     * @param id the id, also the default path in the file
     * @return a builder of text setting
     */
    @NotNull
    public static TextSettingBuilder text(@NotNull String id) {
        return new TextSettingBuilder(id);
    }

    /**
     * Starts a setting holding one constant of an enum.
     *
     * @param id       the id, also the default path in the file
     * @param enumType the enum
     * @param <E>      the enum type
     * @return a builder of setting holding one constant of the enum
     */
    @NotNull
    public static <E extends Enum<E>> EnumSettingBuilder<E> enumeration(@NotNull String id, @NotNull Class<E> enumType) {
        return new EnumSettingBuilder<>(id, SettingTypes.enumeration(enumType));
    }

    /**
     * Starts a setting holding a list of constants of an enum.
     *
     * @param id       the id, also the default path in the file
     * @param enumType the enum
     * @param <E>      the enum type
     * @return a builder of setting holding a list of constants of the enum
     */
    @NotNull
    public static <E extends Enum<E>> ListSettingBuilder<E> enumList(@NotNull String id, @NotNull Class<E> enumType) {
        return new ListSettingBuilder<>(id, SettingTypes.list(SettingTypes.enumeration(enumType)));
    }

    /**
     * Starts a setting holding a list of texts.
     *
     * @param id the id, also the default path in the file
     * @return a builder of setting holding a list of texts
     */
    @NotNull
    public static ListSettingBuilder<String> textList(@NotNull String id) {
        return new ListSettingBuilder<>(id, SettingTypes.list(SettingTypes.STRING));
    }

    /**
     * Starts a setting holding a list of elements of any type.
     *
     * @param id          the id, also the default path in the file
     * @param elementType the type of the elements
     * @param <E>         the element type
     * @return a builder of setting holding a list
     */
    @NotNull
    public static <E> ListSettingBuilder<E> list(@NotNull String id, @NotNull SettingType<E> elementType) {
        return new ListSettingBuilder<>(id, SettingTypes.list(elementType));
    }

    /**
     * Starts a duration setting.
     *
     * @param id   the id, also the default path in the file
     * @param unit the unit of a bare number in the file
     * @return a builder of {@link Duration} setting
     */
    @NotNull
    public static DurationSettingBuilder duration(@NotNull String id, @NotNull ChronoUnit unit) {
        return new DurationSettingBuilder(id, SettingTypes.duration(unit));
    }

    /**
     * Starts a setting of any type.
     *
     * @param id   the id, also the default path in the file
     * @param type the type of the value, built-in or an addon's
     * @param <T>  the type of the value
     * @return a builder of setting of this type
     */
    @NotNull
    public static <T> GenericSettingBuilder<T> of(@NotNull String id, @NotNull SettingType<T> type) {
        return new GenericSettingBuilder<>(id, type);
    }

    static void checkId(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid setting id '" + id + "', expected " + ID.pattern());
        }
    }

    static String humanize(String id) {
        String last = id.substring(id.lastIndexOf('.') + 1).replace('-', ' ').replace('_', ' ').trim();
        if (last.isEmpty()) {
            return id;
        }
        return last.substring(0, 1).toUpperCase(Locale.ROOT) + last.substring(1);
    }

    /**
     * Returns the id.
     *
     * @return the id, unique in its schema
     */
    @NotNull
    public String id() {
        return this.id;
    }

    /**
     * Returns the path.
     *
     * @return the path of the value in the file, with {@code .} between sections
     */
    @NotNull
    public String path() {
        return this.path;
    }

    /**
     * Returns the type.
     *
     * @return the type of the value
     */
    @NotNull
    public SettingType<T> type() {
        return this.type;
    }

    /**
     * Returns the default value.
     *
     * @return the value used when the file does not have one, or has one that cannot be read
     */
    @NotNull
    public T defaultValue() {
        return this.defaultValue;
    }

    /**
     * Returns the category.
     *
     * @return the category, or null when the setting has none
     */
    @Nullable
    public SettingCategory category() {
        return this.category;
    }

    /**
     * Returns the label shown by editors.
     *
     * @return the MiniMessage label; the last part of the id made readable when none was given
     */
    @NotNull
    public String label() {
        return this.label;
    }

    /**
     * Returns the description shown by editors.
     *
     * @return the MiniMessage description, or null
     */
    @Nullable
    public String description() {
        return this.description;
    }

    /**
     * Returns the apply mode.
     *
     * @return when a new value takes effect
     */
    @NotNull
    public ApplyMode applyMode() {
        return this.applyMode;
    }

    /**
     * Returns whether the setting is sensitive.
     *
     * @return whether a change can harm the server (commands run as operator, downloads…), so editors lock it unless
     * the server allows it
     */
    public boolean isSensitive() {
        return this.sensitive;
    }

    /**
     * Returns whether the setting can be overridden by a menu.
     *
     * @return whether a menu file may change the setting for itself, in its {@code settings} section
     */
    public boolean isMenuOverridable() {
        return this.menuOverridable;
    }

    /**
     * Returns the permission of the setting.
     *
     * @return the permission needed to edit the setting, in addition to its category's, or null for none
     */
    @Nullable
    public String permission() {
        return this.permission;
    }

    /**
     * Returns the validators.
     *
     * @return the validators, in order
     */
    @NotNull
    public List<SettingValidator<? super T>> validators() {
        return this.validators;
    }

    /**
     * Returns the value of a presentation hint.
     *
     * @param attribute the hint
     * @param <V>       the type of the hint's value
     * @return the value of the hint, if the setting has it
     */
    @NotNull
    @SuppressWarnings("unchecked")
    public <V> Optional<V> attribute(@NotNull SettingAttribute<V> attribute) {
        return Optional.ofNullable((V) this.attributes.get(attribute));
    }

    /**
     * Returns the presentation hints.
     *
     * @return every presentation hint of the setting
     */
    @NotNull
    public Map<SettingAttribute<?>, Object> attributes() {
        return this.attributes;
    }

    /**
     * Returns whether the setting is shown, given the values of the others.
     *
     * @param values the values of the other settings, pending changes included
     * @return whether editors show the setting
     */
    public boolean isVisible(@NotNull SettingsView values) {
        return this.visibleIf.test(values);
    }

    /**
     * Runs the validators. The value is kept in the result whatever they say.
     *
     * @param value the value
     * @return the value, with a problem for each failed validator
     */
    @NotNull
    public SettingResult<T> validate(@NotNull T value) {
        List<SettingMessage> problems = new ArrayList<>();
        for (SettingValidator<? super T> validator : this.validators) {
            SettingMessage problem = validator.check(value);
            if (problem != null) {
                problems.add(problem);
            }
        }
        return SettingResult.partial(value, problems);
    }

    /**
     * Reads the value of the setting in a file. A missing value gives the default. A value that cannot be read gives the
     * default with the reason. A value refused by a validator is kept, with the problems: it is reported, never changed
     * behind the admin's back.
     *
     * @param section the root of the file
     * @return the value and its problems
     */
    @NotNull
    public SettingResult<T> read(@NotNull ConfigurationSection section) {
        Object raw = section.get(this.path);
        if (raw == null || raw instanceof ConfigurationSection) {
            return raw == null ? SettingResult.ok(this.defaultValue) : SettingResult.partial(this.defaultValue, List.of(SettingMessages.message(SettingMessages.SECTION)));
        }
        SettingResult<T> result = this.type.read(raw);
        if (!result.hasValue()) {
            return SettingResult.partial(this.defaultValue, result.problems());
        }
        return result.withProblems(this.validate(result.value()).problems());
    }

    /**
     * Writes a value of the setting in a file.
     *
     * @param section the root of the file
     * @param value   the value to write at {@link #path()}
     */
    public void write(@NotNull ConfigurationSection section, @NotNull T value) {
        section.set(this.path, this.type.write(value));
    }

    /**
     * Reads a value typed by a player or given to a command, and validates it.
     *
     * @param text the text
     * @return the value when it is valid ({@link SettingResult#isSuccess()}), else the problems
     */
    @NotNull
    public SettingResult<T> parse(@NotNull String text) {
        SettingResult<T> result = this.type.parse(text);
        if (!result.hasValue()) {
            return result;
        }
        return result.withProblems(this.validate(result.value()).problems());
    }

    /**
     * Formats a value as text.
     *
     * @param value the value
     * @return the value as text, as {@link #parse} reads it
     */
    @NotNull
    public String format(@NotNull T value) {
        return this.type.format(value);
    }

    @Override
    public String toString() {
        return "Setting{" + this.id + "}";
    }
}
