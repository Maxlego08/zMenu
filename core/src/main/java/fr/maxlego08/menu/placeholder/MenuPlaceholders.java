package fr.maxlego08.menu.placeholder;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import fr.maxlego08.menu.api.menu.pagination.PaginationManager;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderContext;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.common.utils.builder.TimerBuilder;
import net.objecthunter.exp4j.ExpressionBuilder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * zMenu's menu, pagination, math, statistic, global, time, player inventory and player position placeholders. Every
 * name is a prefix, as before the placeholder rewrite: {@code player_page} also answers {@code player_pageXYZ}. The
 * position ones, newer, answer their name only.
 */
public class MenuPlaceholders extends ZUtils {

    /**
     * @param plugin zMenu
     * @return the placeholders, to register in {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER}
     */
    public List<ZMenuPlaceholder> create(MenuPlugin plugin) {
        MenuService inventoryManager = plugin.getInventoryManager();
        PaginationManager paginationManager = inventoryManager.getPaginationManager();

        return List.of(
                ZMenuPlaceholder.prefix("test").text(context -> "&ctest"),

                ZMenuPlaceholder.prefix("player_page").withoutPlayer("0")
                        .text(context -> String.valueOf(this.menuPage(inventoryManager, id(context)))),
                ZMenuPlaceholder.prefix("player_next_page").withoutPlayer("1")
                        .text(context -> String.valueOf(this.menuPage(inventoryManager, id(context)) + 1)),
                ZMenuPlaceholder.prefix("player_previous_page").withoutPlayer("0")
                        .text(context -> String.valueOf(Math.max(0, this.menuPage(inventoryManager, id(context)) - 1))),
                ZMenuPlaceholder.prefix("player_max_page").withoutPlayer("0")
                        .text(context -> String.valueOf(inventoryManager.findSession(id(context))
                                .filter(session -> session.currentMenu().isPresent()).map(MenuSession::maxPage).orElse(0))),
                ZMenuPlaceholder.prefix("player_previous_inventories").withoutPlayer("0").text(context -> {
                    if (context.onlinePlayer() == null) return "0";
                    return String.valueOf(inventoryManager.findSession(id(context)).map(session -> session.history().size()).orElse(0));
                }),

                ZMenuPlaceholder.prefix("pagination_page_")
                        .text(context -> String.valueOf(page(paginationManager, context))),
                ZMenuPlaceholder.prefix("pagination_page_one_indexed_")
                        .text(context -> paginationManager == null ? "0" : String.valueOf(page(paginationManager, context) + 1)),
                ZMenuPlaceholder.prefix("pagination_next_page_")
                        .text(context -> paginationManager == null ? "0" : String.valueOf(page(paginationManager, context) + 2)),
                ZMenuPlaceholder.prefix("pagination_previous_page_")
                        .text(context -> String.valueOf(Math.max(0, page(paginationManager, context) - 1))),
                ZMenuPlaceholder.prefix("pagination_max_page_").text(context -> maxPage(paginationManager, context)),

                ZMenuPlaceholder.prefix("math_").text(context -> String.valueOf(evaluate(plugin, context))),
                ZMenuPlaceholder.prefix("formatted_math_").text(context -> this.format(evaluate(plugin, context))),

                ZMenuPlaceholder.prefix("statistic_hours_played")
                        .text(context -> String.valueOf(playedTicks(context.player()) / 20 / 60 / 60)),
                ZMenuPlaceholder.prefix("statistic_time_played")
                        .text(context -> TimerBuilder.getStringTime(playedTicks(context.player()) / 20)),

                ZMenuPlaceholder.prefix("global_placeholders_").text(context -> {
                    Object object = plugin.getGlobalPlaceholders().get(context.argument());
                    return object == null ? MessageUtils.text(Message.GLOBAL_PLACEHOLDER_NOT_FOUND) : String.valueOf(object);
                }),

                ZMenuPlaceholder.prefix("time_unix_timestamp").text(context -> String.valueOf(System.currentTimeMillis() / 1000)),
                ZMenuPlaceholder.prefix("time_next_day_unix_timestamp").text(context -> String.valueOf(
                        LocalDateTime.now().toLocalDate().plusDays(1L).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().getEpochSecond())),
                ZMenuPlaceholder.prefix("time_today_start_unix_timestamp").text(context -> String.valueOf(
                        LocalDateTime.now().toLocalDate().atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().getEpochSecond())),

                ZMenuPlaceholder.prefix("player_empty_slots").withoutPlayer("0").text(context -> {
                    Player player = context.onlinePlayer();
                    if (player == null) return "0";
                    int emptySlots = 0;
                    for (ItemStack itemStack : player.getInventory().getStorageContents()) {
                        if (itemStack == null || itemStack.getType() == Material.AIR) emptySlots++;
                    }
                    return String.valueOf(emptySlots);
                }),
                ZMenuPlaceholder.prefix("player_item_count_").withoutPlayer("0").text(context -> {
                    Player player = context.onlinePlayer();
                    if (player == null) return "0";
                    Material material = Material.matchMaterial(context.argument().toUpperCase());
                    if (material == null) return "0";
                    int count = 0;
                    for (ItemStack itemStack : player.getInventory().getStorageContents()) {
                        if (itemStack != null && itemStack.getType() == material) count += itemStack.getAmount();
                    }
                    return String.valueOf(count);
                }),

                position("player_x", Location::getBlockX),
                position("player_y", Location::getBlockY),
                position("player_z", Location::getBlockZ),
                position("player_chunk_x", location -> location.getBlockX() >> 4),
                position("player_chunk_z", location -> location.getBlockZ() >> 4),
                ZMenuPlaceholder.exact("player_world").withoutPlayer("").plain(context -> {
                    Player player = context.onlinePlayer();
                    return player == null ? "" : player.getWorld().getName();
                })
        );
    }

    /**
     * A coordinate of an online player, 0 for an offline one: their last position would be read from their data file.
     */
    private static ZMenuPlaceholder position(String name, ToIntFunction<Location> coordinate) {
        return ZMenuPlaceholder.exact(name).withoutPlayer("0").text(context -> {
            Player player = context.onlinePlayer();
            return player == null ? "0" : String.valueOf(coordinate.applyAsInt(player.getLocation()));
        });
    }

    private static UUID id(PlaceholderContext context) {
        OfflinePlayer player = context.player();
        if (player == null) throw new IllegalStateException("A placeholder needing a player was asked without one");
        return player.getUniqueId();
    }

    /**
     * @return the page of the pagination named by the argument, 0 without a player or a pagination service
     */
    private static int page(PaginationManager paginationManager, PlaceholderContext context) {
        if (paginationManager == null || context.player() == null) return 0;
        return paginationManager.getPage(context.player().getUniqueId(), context.argument());
    }

    /**
     * @return the last page (one indexed) of the pagination named by {@code <context>[:<default>]}
     */
    private static String maxPage(PaginationManager paginationManager, PlaceholderContext context) {
        if (paginationManager == null) return "1";

        String contextId = context.argument();
        String actualContextId = contextId;
        int defaultMaxPage = 0;

        if (contextId.contains(":")) {
            String[] parts = contextId.split(":", 2);
            actualContextId = parts[0];
            try {
                defaultMaxPage = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {
            }
        }

        int storedMaxPage = context.player() == null ? 0 : paginationManager.getMaxPage(context.player().getUniqueId(), actualContextId);
        return String.valueOf(Math.max(storedMaxPage, defaultMaxPage) + 1);
    }

    private static double evaluate(MenuPlugin plugin, PlaceholderContext context) {
        String expression = context.argument().replace("{", "%").replace("}", "%");
        return new ExpressionBuilder(plugin.parse(context.player(), expression)).build().evaluate();
    }

    private static int playedTicks(OfflinePlayer player) {
        return player == null ? 0 : player.getStatistic(Statistic.PLAY_ONE_MINUTE);
    }

    /**
     * @return the page of the menu the player sees, 0 when they see none
     */
    private int menuPage(MenuService inventoryManager, UUID playerId) {
        return inventoryManager.findSession(playerId).filter(session -> session.currentMenu().isPresent()).map(MenuSession::page).orElse(0);
    }
}
