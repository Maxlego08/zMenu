package fr.maxlego08.menu.loader.permissible;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.item.ItemVerification;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.requirement.permissible.ZItemPermissible;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;
import java.util.Map;

@AutoPermissibleLoader
public class ItemPermissibleLoader extends PermissibleLoader {

    private final MenuPlugin plugin;

    public ItemPermissibleLoader(MenuPlugin plugin) {
        super("item");
        this.plugin = plugin;
    }

    @Override
    public Permissible load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        ButtonService buttonManager = this.plugin.getButtonManager();

        MenuItem menuItemStack;
        if (accessor.contains("item")) {
            menuItemStack = this.plugin.getItemStackService().load(file, (Map<String, Object>) accessor.getObject("item"));
        } else {
            menuItemStack = this.plugin.getItemStackService().load(file, accessor.map());
        }

        int amount = accessor.getInt("amount");
        ItemVerification itemVerification = ItemVerification.valueOf(accessor.getString("verification", ItemVerification.SIMILAR.name()));

        List<Action> denyActions = this.loadAction(buttonManager, accessor, "deny", path, file);
        List<Action> successActions = this.loadAction(buttonManager, accessor, "success", path, file);

        return new ZItemPermissible(menuItemStack, amount, denyActions, successActions, itemVerification);
    }
}
