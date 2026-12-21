package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Checks a value of a {@link Setting}. Common checks are in {@link SettingValidators}.
 *
 * @param <T> the type of the value
 */
@FunctionalInterface
public interface SettingValidator<T> {

    /**
     * Checks a value.
     *
     * @param value the value to check
     * @return what is wrong with it ({@link SettingMessages} for the built-in messages, {@link SettingMessage#of(String)}
     * for a text shown as written), or null when it is valid
     */
    @Nullable
    SettingMessage check(@NotNull T value);
}
