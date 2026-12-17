package fr.maxlego08.menu.settings.editor;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One input of a settings page, independent of Paper so the editor can be tested without a server.
 * {@link PaperSettingsView} turns it into a dialog input.
 */
public interface SettingInput {

    /**
     * @return the key of the input, unique on its page
     */
    @NotNull
    String key();

    /**
     * @return the label, next to the input
     */
    @NotNull
    Component label();

    /**
     * @return the text shown when the label is hovered, or null
     */
    @Nullable
    Component tooltip();

    /**
     * @param key     the key
     * @param label   the label
     * @param tooltip the text shown when the label is hovered, or null
     * @param initial the value shown
     */
    record Bool(@NotNull String key, @NotNull Component label, @Nullable Component tooltip, boolean initial) implements SettingInput {
    }

    /**
     * @param key     the key
     * @param label   the label
     * @param tooltip the text shown when the label is hovered, or null
     * @param min     the smallest value
     * @param max     the largest value
     * @param step    the step
     * @param initial the value shown, between min and max
     */
    record Slider(@NotNull String key, @NotNull Component label, @Nullable Component tooltip, float min, float max, float step, float initial) implements SettingInput {
    }

    /**
     * @param key     the key
     * @param label   the label
     * @param tooltip the text shown when the label is hovered, or null
     * @param choices the choices, one selected
     */
    record Choice(@NotNull String key, @NotNull Component label, @Nullable Component tooltip, @NotNull List<Option> choices) implements SettingInput {

        public Choice {
            choices = List.copyOf(choices);
        }
    }

    /**
     * @param id       what the input sends when the option is selected
     * @param label    the label
     * @param selected whether it is the selected option
     */
    record Option(@NotNull String id, @NotNull Component label, boolean selected) {
    }

    /**
     * @param key       the key
     * @param label     the label
     * @param tooltip   the text shown when the label is hovered, or null
     * @param initial   the text shown
     * @param maxLength the largest number of characters
     * @param multiline whether the text has several lines
     */
    record Text(@NotNull String key, @NotNull Component label, @Nullable Component tooltip, @NotNull String initial, int maxLength, boolean multiline) implements SettingInput {
    }
}
