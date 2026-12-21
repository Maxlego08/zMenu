package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Placeholder;
import fr.robie.minimessageflow.Template;
import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sends zMenu's {@link Message}s. Each message is compiled once ({@link Messages}) and rendered with
 * {@link Placeholders}: register what a player or a file gives with {@code registerRaw} (shown as written),
 * formatting written by the server owner with {@code register}, a number with {@code registerNumber} and a text
 * rendered before with {@code registerComponent}.
 *
 * @author Maxence
 */
public abstract class MessageUtils extends LocationUtils {

    /**
     * Sends a message without value, after zMenu's prefix.
     */
    public static void message(@NotNull CommandSender sender, @NotNull Message message) {
        message(sender, message, new Placeholders());
    }

    /**
     * Sends a message: after zMenu's prefix in the chat, in the action bar, or centered, as {@code messages.yml} says.
     *
     * @param sender the receiver
     * @param message the message
     * @param values  its values
     */
    public static void message(@NotNull CommandSender sender, @NotNull Message message, @NotNull Placeholders values) {
        CompiledMessage compiled = Messages.get(message);
        switch (compiled.type()) {
            case NONE -> {
            }
            case WITHOUT_PREFIX -> send(sender, compiled, false, values);
            case ACTION -> actionBar(sender, compiled, values);
            case TCHAT_AND_ACTION -> {
                send(sender, compiled, true, values);
                actionBar(sender, compiled, values);
            }
            case CENTER -> {
                for (Template template : compiled.templates()) {
                    String legacy = LegacyComponentSerializer.legacySection().serialize(template.render(values.values(), sender));
                    sender.sendMessage(LegacyComponentSerializer.legacySection().deserialize(getCenteredMessage(legacy)));
                }
            }
            default -> send(sender, compiled, true, values);
        }
    }

    /**
     * Sends a message without zMenu's prefix, whatever its type.
     */
    public static void messageWO(@NotNull CommandSender sender, @NotNull Message message) {
        messageWO(sender, message, new Placeholders());
    }

    /**
     * Sends a message without zMenu's prefix, whatever its type.
     *
     * @param sender the receiver
     * @param message the message
     * @param values  its values
     */
    public static void messageWO(@NotNull CommandSender sender, @NotNull Message message, @NotNull Placeholders values) {
        send(sender, Messages.get(message), false, values);
    }

    /**
     * @param message the message
     * @param values  its values
     * @param viewer  who reads it, for PlaceholderAPI, or null
     * @return the first line of the message, without prefix
     */
    @NotNull
    public static Component component(@NotNull Message message, @NotNull Placeholders values, @Nullable Pointered viewer) {
        return Messages.get(message).templates().getFirst().render(values.values(), viewer);
    }

    /**
     * @param message the message
     * @param values  its values
     * @param viewer  who reads it, for PlaceholderAPI, or null
     * @return the first line of the message as text (colour codes kept), for the console and plain strings
     */
    @NotNull
    public static String text(@NotNull Message message, @NotNull Placeholders values, @Nullable Pointered viewer) {
        return Messages.get(message).texts().getFirst().render(values.values(), viewer);
    }

    /**
     * @param message a message without value
     * @return its first line as text
     */
    @NotNull
    public static String text(@NotNull Message message) {
        return text(message, new Placeholders(), null);
    }

    /**
     * Sends text written in code or by the server owner (no value) after zMenu's prefix.
     */
    public static void sendText(@NotNull CommandSender sender, @NotNull String text) {
        sendText(sender, text, new Placeholders());
    }

    /**
     * Sends text written in code after zMenu's prefix, its values given as placeholders.
     *
     * @param sender the receiver
     * @param text   text written in code, with {@code %key%} placeholders
     * @param values its values
     */
    public static void sendText(@NotNull CommandSender sender, @NotNull String text, @NotNull Placeholders values) {
        Component prefix = Messages.get(Message.PREFIX).templates().getFirst().render(new Placeholders().values(), sender);
        sender.sendMessage(prefix.append(TextService.get().flow().format(text, values.values(), sender)));
    }

    /**
     * @param viewer who reads it, for PlaceholderAPI
     * @param text   text written in code or by the server owner (MiniMessage or legacy codes), without value
     * @return the text formatted
     */
    @NotNull
    public static Component format(@NotNull CommandSender viewer, @NotNull String text) {
        return TextService.get().flow().format(text, Placeholder.empty(), viewer);
    }

    /**
     * @param text text written in code or by the server owner (MiniMessage or legacy codes), without value
     * @return the text formatted, without viewer
     */
    @NotNull
    public static Component format(@NotNull String text) {
        return TextService.get().flow().format(text);
    }

    private static void send(CommandSender sender, CompiledMessage message, boolean prefix, Placeholders values) {
        for (Template template : prefix ? message.prefixed() : message.templates()) {
            sender.sendMessage(template.render(values.values(), sender));
        }
    }

    private static void actionBar(CommandSender sender, CompiledMessage message, Placeholders values) {
        Component component = message.templates().getFirst().render(values.values(), sender);
        if (sender instanceof Player player) {
            player.sendActionBar(component);
        } else {
            sender.sendMessage(component);
        }
    }

    protected static String getCenteredMessage(String message) {
        if (message == null || message.isEmpty()) return "";

        int messagePxSize = 0;
        boolean previousCode = false;
        boolean isBold = false;

        for (char c : message.toCharArray()) {
            if (c == '§') {
                previousCode = true;
            } else if (previousCode) {
                previousCode = false;
                isBold = c == 'l' || c == 'L';
            } else {
                DefaultFontInfo dFI = DefaultFontInfo.getDefaultFontInfo(c);
                messagePxSize += isBold ? dFI.getBoldLength() : dFI.getLength();
                messagePxSize++;
            }
        }

        int halvedMessageSize = messagePxSize / 2;
        int CENTER_PX = 154;
        int toCompensate = CENTER_PX - halvedMessageSize;
        int spaceLength = DefaultFontInfo.SPACE.getLength() + 1;
        int compensated = 0;
        StringBuilder sb = new StringBuilder();
        while (compensated < toCompensate) {
            sb.append(" ");
            compensated += spaceLength;
        }
        return sb + message;
    }
}
