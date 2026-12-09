package fr.maxlego08.menu.placeholder;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * The {@code zmenu} PlaceholderAPI expansion: {@code %zmenu_<key>%} for other plugins (scoreboards, holograms...),
 * resolved by {@link PlaceholderService}. PlaceholderAPI takes text, so a component is given as legacy text and a
 * plain value as written.
 */
public class DistantPlaceholder extends PlaceholderExpansion {

    private final MenuPlugin plugin;

    public DistantPlaceholder(@NotNull MenuPlugin plugin) {
        super();
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getAuthor() {
        return this.plugin.getDescription().getAuthors().getFirst();
    }

    @Override
    public @NotNull String getIdentifier() {
        return "zmenu";
    }

    @Override
    public @NotNull String getVersion() {
        return this.plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        PlaceholderService service = PlaceholderService.installed();
        return service == null ? null : service.resolve(params, offlinePlayer).asText();
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        return this.onRequest(player, params);
    }

}
