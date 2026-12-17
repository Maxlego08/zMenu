package fr.maxlego08.menu.api.dialog.canvas;

import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Values;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What an element needs to draw itself for one player. One context is made for each canvas drawn, and the
 * placeholders it resolves are kept until the canvas is drawn, so a placeholder used by several keys is
 * parsed once.
 *
 * @param plugin        The plugin.
 * @param canvasManager The canvas manager.
 * @param player        The player the canvas is drawn for.
 * @param engine        The inventory engine to check requirements with.
 * @param metaUpdater   The text formatter.
 * @param placeholders  The placeholders of the dialog being opened.
 * @param dialog        The dialog holding the canvas, or null when it is drawn outside a dialog.
 * @param resolved      The placeholders already resolved for this canvas, by text as written, shared with the
 *                      contexts made by {@link #with(Map)} for the texts without their own placeholders.
 * @param local         The placeholders added by {@link #with(Map)}, as {@code %name%}.
 * @param localResolved The texts holding one of the {@code local} placeholders, resolved in this context only.
 * @param scope         What this drawing of the canvas shares: a per-drawing cache and the list entry drawn.
 */
public record CanvasRenderContext(@NotNull MenuPlugin plugin, @NotNull CanvasManager canvasManager, @NotNull Player player,
                                  @NotNull MenuView engine, @NotNull MetaUpdater metaUpdater,
                                  @NotNull Placeholders placeholders, @Nullable DialogInventory dialog, @NotNull Map<String, String> resolved,
                                  @NotNull Set<String> local, @NotNull Map<String, String> localResolved, @NotNull CanvasScope scope) {

    private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s]+%");
    private static final String ENTRY_PREFIX = "entry_";

    /**
     * Creates the context of a new drawing, with no placeholder resolved yet and a new scope.
     *
     * @param plugin        The plugin.
     * @param canvasManager The canvas manager.
     * @param player        The player the canvas is drawn for.
     * @param engine        The inventory engine to check requirements with.
     * @param metaUpdater   The text formatter.
     * @param placeholders  The placeholders of the dialog being opened.
     * @param dialog        The dialog holding the canvas, or null when it is drawn outside a dialog.
     */
    public CanvasRenderContext(@NotNull MenuPlugin plugin, @NotNull CanvasManager canvasManager, @NotNull Player player, @NotNull MenuView engine,
                               @NotNull MetaUpdater metaUpdater, @NotNull Placeholders placeholders, @Nullable DialogInventory dialog) {
        this(plugin, canvasManager, player, engine, metaUpdater, placeholders, dialog, new HashMap<>(), Set.of(), new HashMap<>(), CanvasScope.create());
    }

    /**
     * Returns the data of the opening, read from the player's menu session.
     *
     * @return the data the dialog the canvas is drawn in was opened with
     */
    public @NotNull OpenData data() {
        return this.player == null ? OpenData.empty() : this.plugin.getInventoryManager().findSession(this.player.getUniqueId()).map(MenuSession::data)
                .orElse(OpenData.empty());
    }

    /**
     * The context of an entry of a list fed by a {@link fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource}:
     * {@code %entry%} (the id), {@code %entry_<field>%}, the item fields ({@code %entry_material%},
     * {@code %entry_amount%}, {@code %entry_item_name%}), {@code %index%} (from 0) and {@code %number%} (from 1). The
     * values of the entry are shown as written.
     *
     * @param list  the name of the list
     * @param entry the entry
     * @param index its index among the entries, from 0
     * @return the context
     */
    public @NotNull CanvasRenderContext withEntry(@NotNull String list, @NotNull CanvasEntry entry, int index) {
        Placeholders child = this.placeholders.child();
        child.registerRaw("entry", entry.id());
        child.register("index", String.valueOf(index));
        child.register("number", String.valueOf(index + 1));
        Map<String, String> fields = new HashMap<>(entry.fields());
        ItemStack item = entry.item();
        if (item != null) {
            fields.putIfAbsent("material", item.getType().getKey().getKey());
            fields.putIfAbsent("amount", String.valueOf(item.getAmount()));
            if (!entry.fields().containsKey("item_name")) child.registerComponent(ENTRY_PREFIX + "item_name", item.effectiveName());
        }
        child.registerRawLookup(ENTRY_PREFIX, fields::get);
        Set<String> names = new HashSet<>(this.local);
        names.addAll(Set.of("%entry%", "%index%", "%number%", "%" + ENTRY_PREFIX));
        return new CanvasRenderContext(this.plugin, this.canvasManager, this.player, this.engine, this.metaUpdater, child, this.dialog, this.resolved,
                Set.copyOf(names), new HashMap<>(), this.scope.withEntry(list, entry));
    }

    /**
     * The click event of an element, on the one click path: see
     * {@link CanvasManager#click(CanvasRenderContext, String, Predicate)}.
     *
     * @param element the name of the element
     * @param actions the element's own requirements and actions, given the player who clicked; true draws the dialog
     *                again
     * @return the click event
     */
    public @NotNull ClickEvent click(@NotNull String element, @NotNull Predicate<Player> actions) {
        return this.canvasManager.click(this, element, actions);
    }

    /**
     * Returns whether a plugin handles the clicks of an element.
     *
     * @param element the name of an element
     * @return true when a plugin handles the clicks of the element in this dialog, so it is clickable without actions
     */
    public boolean hasClickHandlers(@NotNull String element) {
        return this.canvasManager.hasClickHandlers(this, element);
    }

    /**
     * The context the actions and requirements of an element run in: the dialog, no view.
     *
     * @param player       the player who clicked
     * @param placeholders the placeholders of the click
     * @return the context
     */
    public @NotNull MenuContext menuContext(@NotNull Player player, @NotNull Placeholders placeholders) {
        return this.plugin.getInventoryManager().context(player, this.dialog, placeholders, MenuTrigger.DIALOG);
    }

    /**
     * A context with more placeholders, such as {@code %value%} or {@code %entry%}. The texts without them
     * keep using the placeholders already resolved for the canvas, so a PlaceholderAPI placeholder shown by
     * every entry of a list is resolved once.
     *
     * @param values The placeholders to add, by name without {@code %}.
     * @return The context.
     */
    public @NotNull CanvasRenderContext with(@NotNull Map<String, String> values) {
        Placeholders child = this.placeholders.child();
        Set<String> names = new HashSet<>(this.local);
        values.forEach((name, value) -> {
            child.register(name, value);
            names.add("%" + name + "%");
        });
        return new CanvasRenderContext(this.plugin, this.canvasManager, this.player, this.engine, this.metaUpdater, child, this.dialog, this.resolved,
                Set.copyOf(names), new HashMap<>(), this.scope);
    }

    private boolean holdsLocal(@NotNull String text) {
        for (String name : this.local) {
            if (text.contains(name)) return true;
        }
        return false;
    }

    /**
     * Resolves the placeholders of a text: zMenu's, then PlaceholderAPI's. A text that is a single placeholder
     * of the dialog ({@code %canvas_name%}, an input value) is not passed to PlaceholderAPI, so a value a player
     * wrote, such as {@code %server_ip%}, is shown as written. The result is kept for the rest of this canvas.
     *
     * @param text The text as written in the configuration.
     * @return The text with its placeholders resolved.
     */
    public @NotNull String resolve(@NotNull String text) {
        if (text.indexOf('%') < 0) return text;
        Map<String, String> cache = this.holdsLocal(text) ? this.localResolved : this.resolved;
        String cached = cache.get(text);
        if (cached != null) return cached;
        String local = this.placeholders.parse(text);
        boolean ownValue = !local.equals(text) && PLACEHOLDER.matcher(text).matches();
        String value = ownValue ? local.replace('\uF000', '%') : this.plugin.parse(this.player, local);
        cache.put(text, value);
        return value;
    }

    /**
     * Resolves placeholders and formats a text for the player, with the tags of placeholder results escaped.
     *
     * @param text The text as written in the configuration.
     * @return The formatted text.
     * @see #format(String, boolean)
     */
    public @NotNull Component format(@NotNull String text) {
        return this.format(text, true);
    }

    /**
     * Formats a text for the player with the canvas's placeholders and PlaceholderAPI. The text is compiled once
     * (MiniMessageFlow keeps it by text) and rendered with the values of this context.
     *
     * @param text               The text as written in the configuration.
     * @param escapePlaceholders True to show the MiniMessage tags and colour codes a placeholder gives as text, so a
     *                           value a player writes, such as a nickname, cannot add colors, fonts or clicks.
     * @return The formatted text.
     */
    public @NotNull Component format(@NotNull String text, boolean escapePlaceholders) {
        Values values = this.placeholders.values();
        if (escapePlaceholders) {
            values = values.child().rawValues(true);
        }
        return TextService.get().flow().format(text, values, this.player);
    }

    /**
     * Resolves each placeholder of a text on its own and escapes the MiniMessage tags of its result; the rest
     * of the text, and placeholders that resolve to themselves, are kept as written.
     *
     * @param text     The text as written in the configuration.
     * @param resolver Resolves one placeholder, such as {@code %player_name%}.
     * @return The text, ready to be read as MiniMessage.
     */
    public static @NotNull String resolveEscaped(@NotNull String text, @NotNull UnaryOperator<String> resolver) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder builder = new StringBuilder(text.length());
        int last = 0;
        while (matcher.find()) {
            builder.append(text, last, matcher.start());
            String placeholder = matcher.group();
            String value = resolver.apply(placeholder);
            builder.append(value.equals(placeholder) ? placeholder : MiniMessage.miniMessage().escapeTags(value));
            last = matcher.end();
        }
        builder.append(text, last, text.length());
        return builder.toString();
    }
}
