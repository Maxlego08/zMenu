package fr.maxlego08.menu.api.text;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sends messages to a {@link org.bukkit.command.CommandSender}.
 */
public interface MessageSender {

    /**
     * Sends a message to the specified {@link CommandSender}.
     *
     * @param sender  The CommandSender to whom the message will be sent.
     * @param message The message to be sent.
     */
    void sendMessage(@NotNull CommandSender sender,@NotNull String message);

    /**
     * Sends a title and subtitle to the player with specified timings for the display. This method provides a way to
     * display prominent messages directly in the player's view, offering an engaging way to present information, alerts,
     * or narrative elements within the game. The timing parameters control the duration of the fade-in, the time the title
     * stays on the screen, and the fade-out duration, allowing for a customizable viewing experience.
     *
     * @param player   The player
     * @param title    The main title text to be displayed at the top of the screen. Can be formatted with color codes.
     * @param subtitle The secondary text to be displayed beneath the main title. Also supports formatting with color codes.
     * @param start    The fade-in duration, in milliseconds.
     * @param duration The time the title and subtitle stay fully visible, in milliseconds.
     * @param end      The fade-out duration, in milliseconds.
     */
    void sendTitle(@NotNull Player player,@Nullable String title, @Nullable String subtitle, long start, long duration, long end);

    /**
     * Sends a message to the player's action bar.
     *
     * @param player  the player
     * @param message the message, formatted by the text engine
     */
    void sendAction(@NotNull Player player,@NotNull String message);
}
