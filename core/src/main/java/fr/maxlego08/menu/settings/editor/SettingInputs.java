package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.settings.ChoiceSettingType;
import fr.maxlego08.menu.api.settings.ListSettingType;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingAttribute;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.SettingType;
import fr.maxlego08.menu.api.settings.SettingTypes;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Chooses the input of a setting from its type and hints, and reads the value a player sent back.
 * <ul>
 *     <li>booleans: a toggle;</li>
 *     <li>choices (enums) of at most {@value #CHOICE_LIMIT} values: a single option;</li>
 *     <li>numbers with a minimum, a maximum and a step, of at most {@value #SLIDER_STEPS} steps, whose value is in
 *     range: a slider (an out-of-range value is shown as text, so it is never clamped by the client);</li>
 *     <li>everything else: text, on several lines for lists (one entry per line).</li>
 * </ul>
 */
public final class SettingInputs {

    static final int CHOICE_LIMIT = 32;
    static final int SLIDER_STEPS = 1000;
    static final int TEXT_LENGTH = 1024;
    static final int MULTILINE_LENGTH = 8192;

    private SettingInputs() {
    }

    /**
     * @param key     the key of the input
     * @param setting the setting
     * @param value   its value
     * @param typed   text the player typed that is not a valid value, shown again instead of the value, or null
     * @return the input
     */
    @NotNull
    public static <T> SettingInput input(@NotNull String key, @NotNull Setting<T> setting, @NotNull T value, @Nullable String typed) {
        return input(key, setting, value, typed, MessageUtils.format(setting.label()), null, choice -> MessageUtils.format(defaultChoiceLabel(setting, choice)));
    }

    /**
     * @param key     the key of the input
     * @param setting the setting
     * @param value   its value
     * @param typed   text the player typed that is not a valid value, shown again instead of the value, or null
     * @param label   the label next to the input
     * @param tooltip the text shown when the label is hovered, or null
     * @param choiceLabels the label of each choice, for settings with choices
     * @return the input
     */
    @NotNull
    public static <T> SettingInput input(@NotNull String key, @NotNull Setting<T> setting, @NotNull T value, @Nullable String typed,
                                         @NotNull Component label, @Nullable Component tooltip, @NotNull Function<Object, Component> choiceLabels) {
        SettingType<T> type = setting.type();
        if (type == SettingTypes.BOOLEAN) {
            return new SettingInput.Bool(key, label, tooltip, (Boolean) value);
        }
        if (type instanceof ChoiceSettingType<T> choices && choices.choices().size() <= CHOICE_LIMIT) {
            List<SettingInput.Option> options = new ArrayList<>();
            for (T choice : choices.choices()) {
                options.add(new SettingInput.Option(type.format(choice), choiceLabels.apply(choice), choice.equals(value)));
            }
            return new SettingInput.Choice(key, label, tooltip, options);
        }
        if (typed == null && isNumber(type)) {
            SettingInput slider = slider(key, setting, (Number) value, label, tooltip);
            if (slider != null) {
                return slider;
            }
        }
        boolean multiline = type instanceof ListSettingType<?> || setting.attribute(SettingAttribute.MULTILINE).orElse(false);
        int maxLength = setting.attribute(SettingAttribute.MAX_LENGTH).orElse(multiline ? MULTILINE_LENGTH : TEXT_LENGTH);
        return new SettingInput.Text(key, label, tooltip, typed == null ? setting.format(value) : typed, Math.max(1, maxLength), multiline);
    }

    private static boolean isNumber(SettingType<?> type) {
        return type == SettingTypes.INTEGER || type == SettingTypes.LONG || type == SettingTypes.DOUBLE;
    }

    private static SettingInput slider(String key, Setting<?> setting, Number value, Component label, Component tooltip) {
        Number min = setting.attribute(SettingAttribute.MIN).orElse(null);
        Number max = setting.attribute(SettingAttribute.MAX).orElse(null);
        Number step = setting.attribute(SettingAttribute.STEP).orElse(null);
        if (min == null || max == null || step == null) {
            return null;
        }
        double low = min.doubleValue();
        double high = max.doubleValue();
        double current = value.doubleValue();
        if (high <= low || (high - low) / step.doubleValue() > SLIDER_STEPS || current < low || current > high) {
            return null;
        }
        return new SettingInput.Slider(key, label, tooltip, (float) low, (float) high, step.floatValue(), (float) current);
    }

    /**
     * @param setting a setting with choices
     * @param choice  one of them
     * @return the {@link SettingAttribute#CHOICE_LABEL} of the setting, else the name made readable
     */
    @NotNull
    @SuppressWarnings("unchecked")
    public static String defaultChoiceLabel(@NotNull Setting<?> setting, @NotNull Object choice) {
        Function<Object, String> labeler = setting.attribute(SettingAttribute.CHOICE_LABEL).orElse(null);
        if (labeler != null) {
            return labeler.apply(choice);
        }
        String name = choice instanceof Enum<?> constant ? constant.name() : ((Setting<Object>) setting).format(choice);
        return humanize(name);
    }

    static String humanize(String name) {
        String words = name.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ');
        return words.isEmpty() ? name : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    /**
     * @param setting a setting
     * @return a hint about what to type, for lists, or null
     */
    @Nullable
    public static SettingMessage hint(@NotNull Setting<?> setting) {
        if (setting.type() instanceof ListSettingType<?> list && list.elementType() instanceof ChoiceSettingType<?> choices) {
            String names = choices.choices().stream().map(choice -> format(list.elementType(), choice)).collect(Collectors.joining(", "));
            return SettingMessages.message(SettingMessages.LIST_HINT_CHOICES, "choices", names);
        }
        if (setting.type() instanceof ListSettingType<?>) {
            return SettingMessages.message(SettingMessages.LIST_HINT);
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <E> String format(SettingType<E> type, Object value) {
        return type.format((E) value).toLowerCase(Locale.ROOT);
    }

    /**
     * Reads the value a player sent for an input.
     *
     * @param setting the setting of the input
     * @param input   the input shown
     * @param values  what the player sent
     * @return the value when it is valid, else the problems
     */
    @NotNull
    public static <T> SettingResult<T> read(@NotNull Setting<T> setting, @NotNull SettingInput input, @NotNull InputValues values) {
        return switch (input) {
            case SettingInput.Bool bool -> {
                Boolean value = values.bool(bool.key());
                yield value == null ? SettingResult.error(SettingMessages.message(SettingMessages.NO_VALUE)) : setting.parse(value.toString());
            }
            case SettingInput.Slider slider -> {
                Float value = values.number(slider.key());
                yield value == null ? SettingResult.error(SettingMessages.message(SettingMessages.NO_VALUE)) : setting.parse(sliderText(setting, value));
            }
            case SettingInput.Choice choice -> {
                String value = values.text(choice.key());
                yield value == null ? SettingResult.error(SettingMessages.message(SettingMessages.NO_VALUE)) : setting.parse(value);
            }
            case SettingInput.Text text -> {
                String value = values.text(text.key());
                yield value == null ? SettingResult.error(SettingMessages.message(SettingMessages.NO_VALUE)) : setting.parse(value);
            }
            default -> SettingResult.error(SettingMessage.of("unknown input"));
        };
    }

    private static String sliderText(Setting<?> setting, float value) {
        if (setting.type() == SettingTypes.DOUBLE) {
            return new BigDecimal(Float.toString(value)).stripTrailingZeros().toPlainString();
        }
        return Long.toString(Math.round((double) value));
    }

    /**
     * @param input  an input
     * @param values what the player sent
     * @return the text the player sent, to show it again when it is invalid, or null for inputs that are not text
     */
    @Nullable
    public static String typed(@NotNull SettingInput input, @NotNull InputValues values) {
        return input instanceof SettingInput.Text text ? values.text(text.key()) : null;
    }
}
