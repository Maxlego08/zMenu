package fr.maxlego08.menu.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.option.OpenLink;
import fr.maxlego08.menu.zcore.utils.ZOpenLink;
import net.kyori.adventure.text.event.ClickEvent.Action;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Locale;

public class OpenLinkLoader implements Loader<OpenLink> {

    private final MenuPlugin plugin;

    public OpenLinkLoader(MenuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public OpenLink load(@NotNull LoadContext context) throws InventoryException {
        YamlConfiguration configuration = context.configuration();
        String path = context.path();

        Action action = Action.valueOf(configuration.getString(path + "action", "OPEN_URL").toUpperCase(Locale.ROOT));
        String link = configuration.getString(path + "link");
        String message = configuration.getString(path + "message");
        String replace = configuration.getString(path + "replace");
        List<String> hover = configuration.getStringList(path + "hover");

        return new ZOpenLink(this.plugin, action, message, link, replace, hover);
    }

}
