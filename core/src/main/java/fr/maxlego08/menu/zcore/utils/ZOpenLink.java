package fr.maxlego08.menu.zcore.utils;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.menu.option.OpenLink;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.MiniMessageFlow;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
import fr.robie.minimessageflow.Values;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.event.ClickEvent.Action;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class ZOpenLink extends ZUtils implements OpenLink {

    private final MenuPlugin plugin;
    private final Action action;
    private final String message;
    private final String link;
    private final String replace;
    private final List<String> hover;
    /**
     * The clickable text and its hover, compiled once; null when the link is not valid.
     */
    private final transient Template messageTemplate;
    private final transient TemplateList hoverTemplates;

    /**
     * @param action  - The action
     * @param message - The message
     * @param link    - The link
     * @param replace - The replacement
     * @param hover   - The hover messages
     */
    public ZOpenLink(MenuPlugin plugin, Action action, String message, String link, String replace, List<String> hover) {
        this.plugin = plugin;
        this.action = action;
        this.message = message;
        this.link = link;
        this.replace = replace;
        this.hover = hover;
        boolean valid = this.isValid();
        this.messageTemplate = valid ? TextService.get().flow().compile(message) : null;
        this.hoverTemplates = valid ? TextService.get().flow().compileList(hover) : null;
    }

    public String getMessage() {
        return this.message;
    }

    public String getLink() {
        return this.link;
    }

    public String getReplace() {
        return this.replace;
    }

    public List<String> getHover() {
        return this.hover;
    }

    @Override
    public Action getAction() {
        return this.action;
    }

    /**
     * Sends the messages, each rendered for the player (PlaceholderAPI included). In a message holding the
     * {@code replace} text, it is replaced by the clickable {@code message}, which does {@code action} with
     * {@code link} and shows {@code hover}; the parts before and after it are formatted on their own.
     */
    @Override
    public void send(@NonNull Player player, @NonNull List<String> messages) {
        this.send(player, messages, new Placeholders());
    }

    @Override
    public void send(@NonNull Player player, @NonNull List<String> messages, @NonNull Placeholders placeholders) {
        Values values = placeholders.values();
        MiniMessageFlow flow = TextService.get().flow();
        for (String message : messages) {
            int at = this.messageTemplate == null ? -1 : message.indexOf(this.replace);
            if (at < 0) {
                player.sendMessage(flow.format(message, values, player));
                continue;
            }
            Component click = this.messageTemplate.render(values, player)
                    .clickEvent(clickEvent(this.action, this.link))
                    .hoverEvent(HoverEvent.showText(Component.join(JoinConfiguration.newlines(), this.hoverTemplates.render(values, player))));
            player.sendMessage(Component.text()
                    .append(flow.format(message.substring(0, at), values, player))
                    .append(click)
                    .append(flow.format(message.substring(at + this.replace.length()), values, player))
                    .build());
        }
    }

    /**
     * Whether a click in the chat can do this action with a text value: open a link, run or suggest a command, or copy
     * a text. The client refuses the others, or they need another kind of value.
     */
    public static boolean isSupported(@NonNull Action action) {
        return action == Action.OPEN_URL || action == Action.RUN_COMMAND || action == Action.SUGGEST_COMMAND || action == Action.COPY_TO_CLIPBOARD;
    }

    /**
     * The click event of an action, with {@code link} as its value; an unsupported action opens it as a URL.
     */
    static @NonNull ClickEvent clickEvent(@NonNull Action action, @NonNull String link) {
        if (action == Action.RUN_COMMAND) return ClickEvent.runCommand(link);
        if (action == Action.SUGGEST_COMMAND) return ClickEvent.suggestCommand(link);
        if (action == Action.COPY_TO_CLIPBOARD) return ClickEvent.copyToClipboard(link);
        return ClickEvent.openUrl(link);
    }

    @Override
    public boolean isValid() {
        return this.action != null && this.replace != null && this.hover != null && this.link != null
                && this.message != null && this.plugin != null;
    }
}
