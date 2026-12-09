package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Objects;

/**
 * Builds a {@link Duration} {@link Setting}. Created by {@link Setting#duration}.
 */
public final class DurationSettingBuilder extends SettingBuilder<Duration, DurationSettingBuilder> {

    private Duration min;
    private Duration max;

    DurationSettingBuilder(@NotNull String id, @NotNull DurationSettingType type) {
        super(id, type);
    }

    @Override
    protected @NotNull DurationSettingBuilder self() {
        return this;
    }

    /**
     * Sets the shortest valid duration.
     *
     * @param min the minimum, inclusive
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public DurationSettingBuilder min(@NotNull Duration min) {
        this.min = Objects.requireNonNull(min, "min");
        return this;
    }

    /**
     * Sets the longest valid duration.
     *
     * @param max the maximum, inclusive
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public DurationSettingBuilder max(@NotNull Duration max) {
        this.max = Objects.requireNonNull(max, "max");
        return this;
    }

    /**
     * Sets the shortest and longest valid durations.
     *
     * @param min the minimum, inclusive
     * @param max the maximum, inclusive
     * @return this builder
     */
    @Contract("_, _ -> this")
    @NotNull
    public DurationSettingBuilder range(@NotNull Duration min, @NotNull Duration max) {
        return this.min(min).max(max);
    }

    @Override
    protected void complete() {
        if (this.min != null || this.max != null) {
            this.validators.add(0, SettingValidators.range(this.min, this.max, this.type::format));
        }
    }
}
