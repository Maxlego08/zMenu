package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.BedrockAction;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;

public class BedrockLoader extends ActionLoader {
    private final ZMenuPlugin plugin;
    private final BedrockService bedrockManager;

    public BedrockLoader(ZMenuPlugin plugin, BedrockService bedrockManager) {
        super("bedrock");
        this.plugin = plugin;
        this.bedrockManager = bedrockManager;
    }

    @Override
    public Action load(@NonNull String path, @NonNull TypedMapAccessor accessor, @NonNull File file) {
        String bedrock = accessor.getString("bedrock");
        String plugin = accessor.getString("plugin", null);
        List<String> arguments = accessor.getStringList("arguments");
        return new BedrockAction(this.bedrockManager, this.plugin.getCommandManager(), bedrock, plugin, arguments);
    }
}
