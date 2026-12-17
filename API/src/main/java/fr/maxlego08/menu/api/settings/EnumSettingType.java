package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The constants of an enum, read by name without case; {@code -} and spaces are read as {@code _}.
 * Created by {@link SettingTypes#enumeration(Class)}.
 *
 * @param <E> the enum
 */
public final class EnumSettingType<E extends Enum<E>> implements ChoiceSettingType<E> {

    private final Class<E> enumClass;
    private final List<E> choices;

    EnumSettingType(@NotNull Class<E> enumClass) {
        this.enumClass = Objects.requireNonNull(enumClass, "enumClass");
        this.choices = List.of(enumClass.getEnumConstants());
    }

    /**
     * Returns the enum class.
     *
     * @return the enum
     */
    @NotNull
    public Class<E> enumClass() {
        return this.enumClass;
    }

    @Override
    public @NotNull String id() {
        return "enum";
    }

    @Override
    public @NotNull List<E> choices() {
        return this.choices;
    }

    @Override
    public @NotNull SettingResult<E> read(@NotNull Object raw) {
        if (this.enumClass.isInstance(raw)) {
            return SettingResult.ok(this.enumClass.cast(raw));
        }
        return raw instanceof String text ? this.parse(text) : this.unknown(raw.toString());
    }

    @Override
    public @NotNull Object write(@NotNull E value) {
        return value.name();
    }

    @Override
    public @NotNull SettingResult<E> parse(@NotNull String text) {
        String name = text.trim().replace('-', '_').replace(' ', '_');
        for (E constant : this.choices) {
            if (constant.name().equalsIgnoreCase(name)) {
                return SettingResult.ok(constant);
            }
        }
        return this.unknown(text);
    }

    @Override
    public @NotNull String format(@NotNull E value) {
        return value.name();
    }

    private SettingResult<E> unknown(String text) {
        String names = this.choices.stream().map(constant -> constant.name().toLowerCase(Locale.ROOT)).collect(Collectors.joining(", "));
        return SettingResult.error(SettingMessages.message(SettingMessages.UNKNOWN_CHOICE, "value", text, "choices", names));
    }
}
