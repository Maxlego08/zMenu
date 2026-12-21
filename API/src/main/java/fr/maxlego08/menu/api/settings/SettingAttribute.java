package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.Function;

/**
 * A typed key for the presentation hints of a {@link Setting}: what an editor (the settings dialog, a Bedrock form, a
 * command) needs to show it, but that is not part of its value. Keys are compared by identity; addons declare their own
 * with {@link #of(String)}.
 *
 * @param <V> the type of the hint
 */
public final class SettingAttribute<V> {

    /**
     * The smallest value of a number, set by {@link NumberSettingBuilder#min}.
     */
    public static final SettingAttribute<Number> MIN = of("min");

    /**
     * The largest value of a number, set by {@link NumberSettingBuilder#max}.
     */
    public static final SettingAttribute<Number> MAX = of("max");

    /**
     * The step of a number slider, set by {@link NumberSettingBuilder#step}.
     */
    public static final SettingAttribute<Number> STEP = of("step");

    /**
     * The MiniMessage text shown for {@code true}.
     */
    public static final SettingAttribute<String> TRUE_LABEL = of("true-label");

    /**
     * The MiniMessage text shown for {@code false}.
     */
    public static final SettingAttribute<String> FALSE_LABEL = of("false-label");

    /**
     * The largest number of characters of a text.
     */
    public static final SettingAttribute<Integer> MAX_LENGTH = of("max-length");

    /**
     * Whether a text is edited on several lines.
     */
    public static final SettingAttribute<Boolean> MULTILINE = of("multiline");

    /**
     * The MiniMessage label of each choice of a {@link ChoiceSettingType}, or of each element of a list of choices.
     */
    public static final SettingAttribute<Function<Object, String>> CHOICE_LABEL = of("choice-label");

    private final String name;

    private SettingAttribute(@NotNull String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /**
     * Creates a key.
     *
     * @param name the name of the hint, for debugging
     * @param <V>  the type of the hint
     * @return a new key, distinct from every other one
     */
    @NotNull
    public static <V> SettingAttribute<V> of(@NotNull String name) {
        return new SettingAttribute<>(name);
    }

    /**
     * Returns the name.
     *
     * @return the name of the hint
     */
    @NotNull
    public String name() {
        return this.name;
    }

    @Override
    public String toString() {
        return "SettingAttribute{" + this.name + "}";
    }
}
