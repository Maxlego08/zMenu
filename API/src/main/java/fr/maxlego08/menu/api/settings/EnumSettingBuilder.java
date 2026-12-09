package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Function;

/**
 * Builds a {@link Setting} holding one constant of an enum. Created by {@link Setting#enumeration(String, Class)}.
 *
 * @param <E> the enum
 */
public final class EnumSettingBuilder<E extends Enum<E>> extends SettingBuilder<E, EnumSettingBuilder<E>> {

    private final EnumSettingType<E> enumType;

    EnumSettingBuilder(@NotNull String id, @NotNull EnumSettingType<E> type) {
        super(id, type);
        this.enumType = type;
    }

    @Override
    protected @NotNull EnumSettingBuilder<E> self() {
        return this;
    }

    /**
     * Sets the label editors show for each constant.
     *
     * @param labeler the MiniMessage label of each constant ({@link SettingAttribute#CHOICE_LABEL}); the name by default
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public EnumSettingBuilder<E> choiceLabel(@NotNull Function<? super E, String> labeler) {
        Class<E> enumClass = this.enumType.enumClass();
        return this.attribute(SettingAttribute.CHOICE_LABEL, choice -> labeler.apply(enumClass.cast(choice)));
    }

    /**
     * Restricts the valid constants.
     *
     * @param allowed the only constants that are valid
     * @return this builder
     */
    @SafeVarargs
    @Contract("_ -> this")
    @NotNull
    public final EnumSettingBuilder<E> allowed(@NotNull E... allowed) {
        return this.validate(SettingValidators.oneOf(List.of(allowed)));
    }
}
