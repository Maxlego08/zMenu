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
     * @param value the value to check
     * @return what is wrong with it, or null when it is valid
     */
    @Nullable
    String check(@NotNull T value);
}
