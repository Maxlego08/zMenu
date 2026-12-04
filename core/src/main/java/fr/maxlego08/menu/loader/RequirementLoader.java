package fr.maxlego08.menu.loader;

import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.common.utils.ClickTypeParser;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.requirement.ZRequirement;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.bukkit.event.inventory.ClickType;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RequirementLoader implements Loader<Requirement> {

    private final MenuPlugin plugin;

    private final List<ActionPattern> actionPatterns;

    public RequirementLoader(MenuPlugin plugin) {
        this(plugin, List.of());
    }

    /**
     * @param actionPatterns the action patterns of the menu being loaded, that the requirement's actions can use
     */
    public RequirementLoader(MenuPlugin plugin, List<ActionPattern> actionPatterns) {
        this.actionPatterns = actionPatterns;
        this.plugin = plugin;
    }

    @Override
    public Requirement load(@NotNull LoadContext context) throws InventoryException {
        YamlConfiguration configuration = context.configuration();
        String path = context.path();

        File file = context.file();
        List<ActionPattern> actionPatterns = this.actionPatterns;
        ButtonService buttonManager = this.plugin.getButtonManager();
        List<Permissible> permissibles = buttonManager.loadPermissible((List<Map<String, Object>>) configuration.getList(path + "requirements", configuration.getList(path + "requirement", new ArrayList<>())), path, file);
        List<Action> successActions = buttonManager.loadActions((List<Map<String, Object>>) configuration.getList(path + "success", new ArrayList<>()), path + "success", file, actionPatterns,true,false);
        List<Action> denyActions = buttonManager.loadActions((List<Map<String, Object>>) configuration.getList(path + "deny", new ArrayList<>()), path + "deny", file, actionPatterns,false,false);
        List<ClickType> clickTypes = ClickTypeParser.parse(configuration.getStringList(path + "clicks"), MenuSettingsSupport.allClickTypes(configuration, this.plugin.getPatternManager()));
        int miniumRequirement = configuration.getInt(path + "minimumRequirement", configuration.getInt(path + "minimum-requirement", permissibles.size()));

        return new ZRequirement(miniumRequirement, permissibles, denyActions, successActions, clickTypes);
    }
}
