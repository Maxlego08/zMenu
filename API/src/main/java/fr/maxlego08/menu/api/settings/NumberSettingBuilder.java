package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Builds a number {@link Setting}. Created by {@link Setting#integer(String)}, {@link Setting#longNumber(String)} and
 * {@link Setting#decimal(String)}.
 * <p>
 * The bounds are checked by a validator and given to editors as {@link SettingAttribute#MIN} and
 * {@link SettingAttribute#MAX}; a value outside them read from a file is kept and reported, never clamped.
 *
 * @param <N> the number type
 */
public final class NumberSettingBuilder<N extends Number & Comparable<N>> extends SettingBuilder<N, NumberSettingBuilder<N>> {

    private N min;
    private N max;

    NumberSettingBuilder(@NotNull String id, @NotNull SettingType<N> type) {
        super(id, type);
    }

    @Override
    protected @NotNull NumberSettingBuilder<N> self() {
        return this;
    }

    @Contract("_ -> this")
    @NotNull
    public NumberSettingBuilder<N> min(@NotNull N min) {
        this.min = Objects.requireNonNull(min, "min");
        return this;
    }

    @Contract("_ -> this")
    @NotNull
    public NumberSettingBuilder<N> max(@NotNull N max) {
        this.max = Objects.requireNonNull(max, "max");
        return this;
    }

    @Contract("_, _ -> this")
    @NotNull
    public NumberSettingBuilder<N> range(@NotNull N min, @NotNull N max) {
        return this.min(min).max(max);
    }

    /**
     * @param step the step of a slider ({@link SettingAttribute#STEP}); a hint only, typed values need not be multiples
     */
    @Contract("_ -> this")
    @NotNull
    public NumberSettingBuilder<N> step(@NotNull N step) {
        if (step.doubleValue() <= 0) {
            throw new IllegalArgumentException("step must be positive");
        }
        return this.attribute(SettingAttribute.STEP, step);
    }

    @Override
    protected void complete() {
        if (this.min == null && this.max == null) {
            return;
        }
        if (this.min != null) {
            this.attributes.put(SettingAttribute.MIN, this.min);
        }
        if (this.max != null) {
            this.attributes.put(SettingAttribute.MAX, this.max);
        }
        this.validators.add(0, SettingValidators.range(this.min, this.max, this.type::format));
    }
}
