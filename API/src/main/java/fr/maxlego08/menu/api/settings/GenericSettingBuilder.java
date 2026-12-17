package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

/**
 * Builds a {@link Setting} of any {@link SettingType}, such as an addon's. Created by {@link Setting#of}.
 *
 * @param <T> the type of the value
 */
public final class GenericSettingBuilder<T> extends SettingBuilder<T, GenericSettingBuilder<T>> {

    GenericSettingBuilder(@NotNull String id, @NotNull SettingType<T> type) {
        super(id, type);
    }

    @Override
    protected @NotNull GenericSettingBuilder<T> self() {
        return this;
    }
}
