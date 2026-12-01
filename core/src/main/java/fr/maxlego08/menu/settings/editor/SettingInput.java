package fr.maxlego08.menu.settings.editor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One input of a settings page, independent of Paper so the editor can be tested without a server.
 * {@link PaperSettingsView} turns it into a dialog input. Labels are MiniMessage.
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
    String label();

    /**
     * @return the text shown when the label is hovered, or null
     */
    @Nullable
    String tooltip();

    /**
     * @param key     the key
     * @param label   the label
     * @param tooltip the text shown when the label is hovered, or null
     * @param initial the value shown
     */
    record Bool(@NotNull String key, @NotNull String label, @Nullable String tooltip, boolean initial) implements SettingInput {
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
    record Slider(@NotNull String key, @NotNull String label, @Nullable String tooltip, float min, float max, float step, float initial) implements SettingInput {
    }

    /**
     * @param key     the key
     * @param label   the label
     * @param tooltip the text shown when the label is hovered, or null
     * @param choices the choices, one selected
     */
    record Choice(@NotNull String key, @NotNull String label, @Nullable String tooltip, @NotNull List<Option> choices) implements SettingInput {

        public Choice {
            choices = List.copyOf(choices);
        }
    }

    /**
     * @param id       what the input sends when the option is selected
     * @param label    the label
     * @param selected whether it is the selected option
     */
    record Option(@NotNull String id, @NotNull String label, boolean selected) {
    }

    /**
     * @param key       the key
     * @param label     the label
     * @param tooltip   the text shown when the label is hovered, or null
     * @param initial   the text shown
     * @param maxLength the largest number of characters
     * @param multiline whether the text has several lines
     */
    record Text(@NotNull String key, @NotNull String label, @Nullable String tooltip, @NotNull String initial, int maxLength, boolean multiline) implements SettingInput {
    }
}
