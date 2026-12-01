package fr.maxlego08.menu.settings.editor;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One page of the settings editor, independent of Paper. Texts are MiniMessage; values typed by players are escaped
 * by the editor before they get here.
 *
 * @param title   the title
 * @param body    the lines above the inputs
 * @param inputs  the inputs
 * @param buttons the buttons, in order
 * @param exit    the button at the bottom (also run by Escape when the client supports it), or null
 * @param columns how many buttons per row
 */
public record SettingsPage(@NotNull String title, @NotNull List<String> body, @NotNull List<SettingInput> inputs,
                           @NotNull List<Button> buttons, @Nullable Button exit, int columns) {

    public SettingsPage {
        body = List.copyOf(body);
        inputs = List.copyOf(inputs);
        buttons = List.copyOf(buttons);
    }

    /**
     * @param label   the label
     * @param tooltip the tooltip, or null
     * @param action  what a click does
     */
    public record Button(@NotNull String label, @Nullable String tooltip, @NotNull Action action) {
    }

    /**
     * What a click on a button does.
     */
    @FunctionalInterface
    public interface Action {

        /**
         * @param player the player who clicked
         * @param values the values of the inputs of the page
         */
        void run(@NotNull Player player, @NotNull InputValues values);
    }

    /**
     * @param label the label of a button
     * @return the button of this label, or null
     */
    @Nullable
    public Button button(@NotNull String label) {
        if (this.exit != null && this.exit.label().equals(label)) {
            return this.exit;
        }
        return this.buttons.stream().filter(button -> button.label().equals(label)).findFirst().orElse(null);
    }
}
