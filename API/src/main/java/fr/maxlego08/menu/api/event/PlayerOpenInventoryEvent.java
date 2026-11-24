package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class PlayerOpenInventoryEvent extends CancelledMenuEvent {

    private final Player player;
    private final Menu inventory;
    private int page;
    private List<Menu> oldInventories;

    public PlayerOpenInventoryEvent(@NotNull Player player,@NotNull Menu inventory, int page,@NotNull List<Menu> oldInventories) {
        this.player = player;
        this.inventory = inventory;
        this.page = page;
        this.oldInventories = oldInventories;
    }

    @Contract(pure = true)
    @NotNull
    public Player getPlayer() {
        return this.player;
    }

    @Contract(pure = true)
    @NotNull
    public Menu getInventory() {
        return this.inventory;
    }

    @Contract(pure = true)
    public int getPage() {
        return this.page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    @Contract(pure = true)
    @NotNull
    public List<Menu> getOldInventories() {
        return this.oldInventories;
    }

    public void setOldInventories(@NotNull List<Menu> oldInventories) {
        this.oldInventories = oldInventories;
    }
}
