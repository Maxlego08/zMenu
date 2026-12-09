package fr.maxlego08.menu.loader;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;
import fr.maxlego08.menu.pattern.ZActionsPattern;
import fr.maxlego08.menu.common.utils.ZUtils;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.io.File;

public class ActionPatternLoader extends ZUtils implements Loader<ActionPattern> {
    private final ZMenuPlugin plugin;

    public ActionPatternLoader(ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public ActionPattern load(@NotNull LoadContext context) throws InventoryException {
        YamlConfiguration configuration = context.configuration();
        String path = context.path();
        File file = context.file();
        String name = configuration.getString("name");
        if (name == null) {
            throw new InventoryException("ActionPattern name is missing in configuration at path: " + path);
        }
        return new ZActionsPattern(name, this.plugin.getButtonManager().loadActions(configuration,"actions", file), this.plugin.getButtonManager().loadActions(configuration,"deny-actions", file));
    }
}
