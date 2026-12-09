package fr.maxlego08.menu.placeholder;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Replaces the placeholders of text built as a string (commands, requirements, loaders): with PlaceholderAPI, one
 * PlaceholderAPI pass, in which zMenu's expansion answers {@code %zmenu_…%}, so a value is never parsed again; without
 * it, zMenu's own placeholders through {@link PlaceholderService#parse}. The U+F000 that stands for a {@code %}
 * of a dialog input is turned back into {@code %} after.
 */
public final class PlaceholderParser {

    private static volatile boolean placeholderApi;

    private PlaceholderParser() {
    }

    /**
     * Chooses PlaceholderAPI when it is installed, and registers zMenu's expansion in it.
     *
     * @param plugin zMenu
     */
    public static void setup(MenuPlugin plugin) {
        placeholderApi = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        if (placeholderApi) Expansion.register(plugin);
    }

    /**
     * @param player the player, or null
     * @param text   the text, or null
     * @return the text with the values
     */
    @Contract("_, null -> null; _, !null -> !null")
    public static @Nullable String parse(@Nullable OfflinePlayer player, @Nullable String text) {
        if (text == null || text.indexOf('%') < 0) return restorePercent(text);
        if (placeholderApi) return restorePercent(Expansion.parse(player, text));
        PlaceholderService service = PlaceholderService.installed();
        return restorePercent(service == null ? text : service.parse(text, player));
    }

    /**
     * @param player the player, or null
     * @param lines  the lines, or null
     * @return the lines with the values
     */
    @Contract("_, null -> null; _, !null -> !null")
    public static @Nullable List<String> parse(@Nullable OfflinePlayer player, @Nullable List<String> lines) {
        return lines == null ? null : lines.stream().map(line -> parse(player, line)).toList();
    }

    private static String restorePercent(String text) {
        return text == null ? null : text.replace('\uF000', '%');
    }

    /**
     * The calls to PlaceholderAPI, in a class of their own so it is only loaded when PlaceholderAPI is installed.
     */
    private static final class Expansion {

        private static void register(MenuPlugin plugin) {
            new DistantPlaceholder(plugin).register();
        }

        private static String parse(OfflinePlayer player, String text) {
            return PlaceholderAPI.setPlaceholders(player, text);
        }
    }
}
