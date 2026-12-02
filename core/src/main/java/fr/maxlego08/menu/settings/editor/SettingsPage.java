package fr.maxlego08.menu.settings.editor;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One page of the settings editor, independent of Paper, its texts already rendered for the player.
 *
 * @param title   the title
 * @param body    the lines above the inputs
 * @param inputs  the inputs
 * @param buttons the buttons, in order
 * @param exit    the button at the bottom (also run by Escape when the client supports it), or null
 * @param columns how many buttons per row
 */
public record SettingsPage(@NotNull Component title, @NotNull List<Component> body, @NotNull List<SettingInput> inputs,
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
    public record Button(@NotNull Component label, @Nullable Component tooltip, @NotNull Action action) {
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
     * @param label the label of a button, as plain text
     * @return the button of this label, or null
     */
    @Nullable
    public Button button(@NotNull String label) {
        if (this.exit != null && plain(this.exit.label()).equals(label)) {
            return this.exit;
        }
        return this.buttons.stream().filter(button -> plain(button.label()).equals(label)).findFirst().orElse(null);
    }

    /**
     * @param text a rendered text
     * @return its plain text
     */
    @NotNull
    public static String plain(@NotNull Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }
}
