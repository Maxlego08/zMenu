package fr.maxlego08.menu.listener;

import fr.maxlego08.menu.api.item.custom.CustomItemService;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;

public class ItemUpdaterListener extends ListenerAdapter{
    private final CustomItemService itemManager;

    public ItemUpdaterListener(CustomItemService itemManager) {
        this.itemManager = itemManager;
    }

    @Override
    protected void onConnect(PlayerJoinEvent event, Player player) {
        this.itemManager.executeCheckInventoryItems(player);
    }

}
