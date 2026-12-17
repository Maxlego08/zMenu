package fr.maxlego08.menu.dupe;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.dejvokep.boostedyaml.YamlDocument;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.event.MenuItemRemovedEvent;
import fr.maxlego08.menu.api.item.dupe.RemovalSource;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.requirement.actions.DiscordAction;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.utils.discord.DiscordConfiguration;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Runs the {@code anti-dupe-actions} of {@code config.yml} when {@link DupeListener} removes a menu item a player used
 * or moved outside its menu.
 *
 * <p>Each removal first calls {@link MenuItemRemovedEvent}; cancelling it, or the permission
 * {@value #BYPASS_PERMISSION} (declared {@code default: false} in {@code paper-plugin.yml}, so not given to operators),
 * skips the actions (the item is removed anyway). For a player, the actions run at most
 * once every {@code anti-dupe-actions-cooldown} seconds: the removals in between are added up and given to one more run
 * when the cooldown ends, in {@code %count%}.</p>
 *
 * <p>The old {@code enable-anti-dupe-discord-notification}, {@code anti-dupe-discord-webhook-url} and
 * {@code anti-dupe-message} keys still work while {@code anti-dupe-actions} is empty: they become one {@code discord}
 * action.</p>
 */
public class DupeAlertService {

    public static final String BYPASS_PERMISSION = "zmenu.antidupe.bypass";
    private static final String LEGACY_MESSAGE = "**%player%** used %amount% %item_name% from zMenu. It has been removed!";

    private final ZMenuPlugin plugin;
    private final Map<UUID, Window> windows = new ConcurrentHashMap<>();
    private final Cache<Integer, Key> menusByMarker = CacheBuilder.newBuilder().maximumSize(10_000).expireAfterAccess(1, TimeUnit.HOURS).build();
    private volatile List<Action> actions = List.of();

    public DupeAlertService(@NotNull ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * The removals of a player during the cooldown.
     */
    private static final class Window {
        private long nextRun;
        private int pending;
        private boolean flushScheduled;
        private Placeholders last;
    }

    /**
     * Reads {@code anti-dupe-actions}, after the actions are registered and on every reload.
     */
    public void load() {
        FileConfiguration config = this.plugin.getConfig();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> elements = (List<Map<String, Object>>) config.getList("anti-dupe-actions", new ArrayList<>());
        List<Action> loaded = new ArrayList<>(this.plugin.getButtonManager().loadActions(elements, "anti-dupe-actions", this.plugin.getConfigFile()));

        Map<String, Object> legacy = loaded.isEmpty() ? legacyDiscordAction(config.getBoolean("enable-anti-dupe-discord-notification", false),
                config.getString("anti-dupe-discord-webhook-url"), config.getString("anti-dupe-message")) : null;
        if (legacy != null) {
            String webhook = (String) legacy.get("webhook");
            String message = (String) legacy.get("message");
            loaded.add(new DiscordAction(new DiscordConfiguration(webhook, null, message, null, List.of())));
            Logger.info("enable-anti-dupe-discord-notification is replaced by anti-dupe-actions in config.yml. It still works for now; write it as:"
                    + "\nanti-dupe-actions:\n  - type: discord\n    webhook: \"" + webhook + "\"\n    message: \"" + message.replace("\"", "\\\"") + "\"", Logger.LogType.WARNING);
        }
        this.actions = List.copyOf(loaded);
    }

    /**
     * The {@code discord} action written for the 1.1.x keys {@code enable-anti-dupe-discord-notification},
     * {@code anti-dupe-discord-webhook-url} and {@code anti-dupe-message}, as an {@code anti-dupe-actions} entry.
     *
     * @param enabled the value of {@code enable-anti-dupe-discord-notification}
     * @param webhook the value of {@code anti-dupe-discord-webhook-url}, may be null
     * @param message the value of {@code anti-dupe-message}, null for the 1.1.x default
     * @return the entry ({@code type}, {@code webhook}, {@code message}), or null when the alert was off or the webhook is not set
     */
    public static @Nullable Map<String, Object> legacyDiscordAction(boolean enabled, @Nullable String webhook, @Nullable String message) {
        if (!enabled || webhook == null || !webhook.startsWith("https://") || webhook.contains("<")) return null;
        Map<String, Object> action = new LinkedHashMap<>();
        action.put("type", "discord");
        action.put("webhook", webhook);
        action.put("message", (message == null ? LEGACY_MESSAGE : message).replace("%itemname%", "%item_name%"));
        return action;
    }

    /**
     * Migration of {@code config.yml} to version 1: turns the 1.1.x Discord alert keys into an {@code anti-dupe-actions}
     * entry before the update removes them, unless {@code anti-dupe-actions} already has entries.
     *
     * @param document the user's {@code config.yml}, before its keys are merged with the defaults
     */
    public static void migrateLegacyKeys(@NotNull YamlDocument document) {
        List<?> existing = document.getList("anti-dupe-actions", List.of());
        if (existing != null && !existing.isEmpty()) return;
        Map<String, Object> action = legacyDiscordAction(document.getBoolean("enable-anti-dupe-discord-notification", false),
                document.getString("anti-dupe-discord-webhook-url"), document.getString("anti-dupe-message"));
        if (action == null) return;
        document.set("anti-dupe-actions", List.of(action));
    }

    /**
     * @return the actions run for a removed menu item
     */
    public @NotNull List<Action> getActions() {
        return this.actions;
    }

    /**
     * Remembers which menu marks its items with a token, for {@code %menu%}.
     */
    public void rememberMenu(int marker, @NotNull Key menu) {
        this.menusByMarker.put(marker, menu);
    }

    /**
     * @return the menu that marked an item, when still known
     */
    public @Nullable Key menuOf(@NotNull ItemStack itemStack) {
        OptionalInt owner = this.plugin.getDupeManager().getOwner(itemStack);
        return owner.isPresent() ? this.menusByMarker.getIfPresent(owner.getAsInt()) : null;
    }

    /**
     * Called by {@link DupeListener} on the player's thread, once the item is removed.
     *
     * @param itemStack a copy of the removed item
     */
    public void removed(@NotNull Player player, @NotNull ItemStack itemStack, @NotNull RemovalSource source) {
        Location location = player.getLocation();
        Key menu = this.menuOf(itemStack);
        MenuItemRemovedEvent event = new MenuItemRemovedEvent(player, itemStack, source, location, menu);
        event.call();
        if (event.isCancelled() || player.hasPermission(BYPASS_PERMISSION) || this.actions.isEmpty()) return;

        Placeholders placeholders = placeholders(player, itemStack, source, location, menu);
        Window window = this.windows.computeIfAbsent(player.getUniqueId(), uuid -> new Window());
        long now = System.currentTimeMillis();
        long cooldown = Math.max(0, Configuration.antiDupeActionsCooldown) * 1000L;
        synchronized (window) {
            window.last = placeholders;
            if (now >= window.nextRun) {
                window.nextRun = now + cooldown;
                int count = window.pending + 1;
                window.pending = 0;
                this.run(player, placeholders, count);
                return;
            }
            window.pending++;
            if (window.flushScheduled) return;
            window.flushScheduled = true;
            long ticks = Math.max(1, (window.nextRun - now + 49) / 50);
            this.plugin.getScheduler().runAtEntityLater(player, () -> this.flush(player), ticks);
        }
    }

    private void flush(Player player) {
        Window window = this.windows.get(player.getUniqueId());
        if (window == null) return;
        Placeholders last;
        int count;
        synchronized (window) {
            window.flushScheduled = false;
            if (window.pending == 0 || !player.isOnline()) return;
            count = window.pending;
            last = window.last;
            window.pending = 0;
            window.nextRun = System.currentTimeMillis() + Math.max(0, Configuration.antiDupeActionsCooldown) * 1000L;
        }
        this.run(player, last, count);
    }

    /**
     * Runs the removals still waiting for the cooldown, when the player leaves, and forgets them.
     */
    public void forget(@NotNull Player player) {
        Window window = this.windows.get(player.getUniqueId());
        if (window != null) {
            int count;
            Placeholders last;
            synchronized (window) {
                count = window.pending;
                last = window.last;
                window.pending = 0;
            }
            if (count > 0 && last != null) this.run(player, last, count);
        }
        this.windows.remove(player.getUniqueId());
    }

    private void run(Player player, Placeholders placeholders, int count) {
        placeholders.register("count", String.valueOf(count));
        MenuContext context = this.plugin.getInventoryManager().context(player, null, placeholders, MenuTrigger.ANTI_DUPE);
        for (Action action : this.actions) {
            try {
                if (action.preExecuteChain(context) == ActionResult.STOP) break;
            } catch (Exception exception) {
                Logger.error("An anti-dupe action failed for " + player.getName(), exception);
            }
        }
    }

    private static Placeholders placeholders(Player player, ItemStack itemStack, RemovalSource source, Location location, @Nullable Key menu) {
        Placeholders placeholders = new Placeholders();
        String itemName = itemName(itemStack);
        placeholders.registerRaw("player", player.getName());
        placeholders.register("uuid", player.getUniqueId().toString());
        placeholders.registerRaw("item_name", itemName);
        placeholders.registerRaw("itemname", itemName);
        placeholders.register("material", itemStack.getType().name().toLowerCase(Locale.ROOT));
        placeholders.register("amount", String.valueOf(itemStack.getAmount()));
        placeholders.register("source", source.id());
        placeholders.register("menu", menu == null ? "" : menu.asString());
        placeholders.register("world", location.getWorld() == null ? "" : location.getWorld().getName());
        placeholders.register("x", String.valueOf(location.getBlockX()));
        placeholders.register("y", String.valueOf(location.getBlockY()));
        placeholders.register("z", String.valueOf(location.getBlockZ()));
        placeholders.register("count", "1");
        return placeholders;
    }

    private static String itemName(ItemStack itemStack) {
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            return PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        }
        return itemStack.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
