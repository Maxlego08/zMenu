package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A {@link SettingType} whose values are a known, finite list, shown as a choice instead of a text field.
 *
 * @param <T> the type of the values
 */
public interface ChoiceSettingType<T> extends SettingType<T> {

    /**
     * Returns the possible values.
     *
     * @return every value, in display order
     */
    @NotNull
    List<T> choices();
}
