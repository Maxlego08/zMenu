package fr.maxlego08.menu.common.placeholder;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import fr.maxlego08.menu.placeholder.DistantPlaceholder;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Replaces PlaceholderAPI's placeholders in text, and zMenu's own {@code %zmenu_...%} ones. Internal: the text engine
 * renders text itself; this backs {@code MenuPlugin#parse} and registers the zMenu PlaceholderAPI expansion.
 */
public interface Placeholder {

    String setPlaceholders(Player player, String string);

    String setPlaceholders(OfflinePlayer player, String string);

    List<String> setPlaceholders(Player player, List<String> list);

    List<String> setPlaceholders(OfflinePlayer player, List<String> list);

    private static String restorePercent(String string) {
        return string == null ? null : string.replace('', '%');
    }

    private static List<String> restorePercent(List<String> list) {
        return list == null ? null : list.stream().map(Placeholder::restorePercent).toList();
    }

    /**
     * Goes through PlaceholderAPI only, once: zMenu's placeholders are resolved by its expansion in the same pass, so a
     * value they return (a command argument a player typed) is never parsed again.
     */
    class Api implements Placeholder {

        /**
         * @param plugin zMenu, whose expansion is registered; null to register none
         */
        public Api(@Nullable MenuPlugin plugin) {
            if (plugin != null) new DistantPlaceholder(plugin).register();
        }

        @Override
        public String setPlaceholders(Player player, String string) {
            return restorePercent(PlaceholderAPI.setPlaceholders(player, string));
        }

        @Override
        public String setPlaceholders(OfflinePlayer player, String string) {
            return restorePercent(PlaceholderAPI.setPlaceholders(player, string));
        }

        @Override
        public List<String> setPlaceholders(Player player, List<String> list) {
            return restorePercent(PlaceholderAPI.setPlaceholders(player, list));
        }

        @Override
        public List<String> setPlaceholders(OfflinePlayer player, List<String> list) {
            return restorePercent(PlaceholderAPI.setPlaceholders(player, list));
        }

    }

    /**
     * Without PlaceholderAPI: zMenu's own placeholders, through {@link PlaceholderService#parse}.
     */
    class Local implements Placeholder {

        private static String parse(OfflinePlayer player, String string) {
            PlaceholderService service = PlaceholderService.installed();
            return restorePercent(service == null ? string : service.parse(string, player));
        }

        @Override
        public String setPlaceholders(Player player, String string) {
            return parse(player, string);
        }

        @Override
        public String setPlaceholders(OfflinePlayer player, String string) {
            return parse(player, string);
        }

        @Override
        public List<String> setPlaceholders(Player player, List<String> list) {
            return this.setPlaceholders((OfflinePlayer) player, list);
        }

        @Override
        public List<String> setPlaceholders(OfflinePlayer player, List<String> list) {
            return list == null ? null : list.stream().map(line -> parse(player, line)).toList();
        }

    }

    class Placeholders {

        private static Placeholder placeholder;

        /**
         * Chooses PlaceholderAPI when it is installed, and registers zMenu's expansion.
         *
         * @param plugin zMenu
         */
        public static void setup(MenuPlugin plugin) {
            placeholder = create(plugin);
        }

        public static Placeholder getPlaceholder() {
            return placeholder == null ? placeholder = create(null) : placeholder;
        }

        private static Placeholder create(@Nullable MenuPlugin plugin) {
            return Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null ? new Api(plugin) : new Local();
        }
    }

}
