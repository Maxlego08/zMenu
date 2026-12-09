package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Function;

/**
 * Builds a {@link Setting} holding a list. Created by {@link Setting#textList(String)}, {@link Setting#enumList} and
 * {@link Setting#list}.
 *
 * @param <E> the type of the elements
 */
public final class ListSettingBuilder<E> extends SettingBuilder<List<E>, ListSettingBuilder<E>> {

    ListSettingBuilder(@NotNull String id, @NotNull ListSettingType<E> type) {
        super(id, type);
    }

    @Override
    protected @NotNull ListSettingBuilder<E> self() {
        return this;
    }

    /**
     * Bounds the number of elements.
     *
     * @param min the smallest number of elements
     * @param max the largest number of elements
     * @return this builder
     */
    @Contract("_, _ -> this")
    @NotNull
    public ListSettingBuilder<E> size(int min, int max) {
        return this.validate(SettingValidators.size(min, max));
    }

    /**
     * Validates each element.
     *
     * @param validator checks each element
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public ListSettingBuilder<E> each(@NotNull SettingValidator<? super E> validator) {
        return this.validate(SettingValidators.each(validator));
    }

    /**
     * Sets the label editors show for each element.
     *
     * @param labeler the MiniMessage label of each element, when the elements are choices ({@link SettingAttribute#CHOICE_LABEL})
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    @SuppressWarnings("unchecked")
    public ListSettingBuilder<E> choiceLabel(@NotNull Function<? super E, String> labeler) {
        return this.attribute(SettingAttribute.CHOICE_LABEL, choice -> labeler.apply((E) choice));
    }
}
