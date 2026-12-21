package fr.maxlego08.menu.api.bedrock;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * What a Bedrock form is built with for one player: the components built so far, the inventory and the placeholders.
 *
 * @param <T> the type of the components of the form
 */
public class BedrockRenderContext<T> extends DialogRenderContext<T, BedrockInventory<?,?,?>, MetaUpdater, MenuPlugin> {

    /**
     * Creates a render context.
     *
     * @param content      the components of the form, filled while it is built
     * @param player       the player the form is built for
     * @param inventory    the Bedrock inventory being built
     * @param metaUpdater  the meta updater
     * @param placeholders the placeholders the texts are rendered with
     * @param plugin       zMenu
     */
    public BedrockRenderContext(List<T> content, Player player, BedrockInventory<?,?,?> inventory, MetaUpdater metaUpdater, Placeholders placeholders, MenuPlugin plugin) {
        super(content, player, inventory, metaUpdater, placeholders, plugin);
    }
}
