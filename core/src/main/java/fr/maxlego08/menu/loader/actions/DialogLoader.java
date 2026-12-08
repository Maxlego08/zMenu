package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.requirement.actions.DialogAction;
import fr.maxlego08.menu.requirement.actions.OpenDataTemplate;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

public class DialogLoader extends ActionLoader {
    private final ZMenuPlugin plugin;
    private final DialogService dialogManager;

    public DialogLoader(ZMenuPlugin plugin, DialogService dialogManager) {
        super("dialog");
        this.plugin = plugin;
        this.dialogManager = dialogManager;
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        String dialog = accessor.getString("dialog");
        String plugin = accessor.getString("plugin", null);
        List<String> arguments = accessor.getStringList("arguments");
        return new DialogAction(this.dialogManager, this.plugin.getCommandManager(), dialog, plugin, arguments, OpenDataTemplate.of(accessor.getObject("data")));
    }
}
