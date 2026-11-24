package fr.maxlego08.menu.api.bedrock;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;

import java.util.List;

public class BedrockRenderContext<T> extends DialogRenderContext<T, BedrockInventory<?,?,?>, MetaUpdater, MenuPlugin> {

    public BedrockRenderContext(List<T> content, Player player, BedrockInventory<?,?,?> inventory, MetaUpdater metaUpdater, Placeholders placeholders, MenuPlugin plugin) {
        super(content, player, inventory, metaUpdater, placeholders, plugin);
    }
}
