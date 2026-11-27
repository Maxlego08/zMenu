package fr.maxlego08.menu.api.menu.engine;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.option.ClearInvType;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public interface BaseInventory extends InventoryHolder {

    @Contract(pure = true)
    @NotNull
    MenuPlugin getPlugin();

    @Contract(pure = true)
    @Nullable
    Player getPlayer();

    @Contract(pure = true)
    boolean isClose();

    /**
     * Returns whether this inventory currently ignores every click, for instance while its opening
     * animation plays.
     *
     * @return true if the inventory is frozen
     */
    default boolean isFrozen() {
        return false;
    }

    @Contract("_, null -> null; _, !null -> !null")
    @Nullable
    ItemButton addItem(int slot, @Nullable ItemStack itemStack);

    @Contract("_, null, _ -> null; _, !null, _ -> !null")
    @Nullable
    ItemButton addItem(int slot, @Nullable ItemStack itemStack, boolean enableAntiDupe);

    @Contract("_, _, null -> null; _, _, !null -> !null")
    @Nullable
    ItemButton addItem(boolean inPlayerInventory, int slot, @Nullable ItemStack itemStack);

    @Contract("_, _, null, _ -> null; _, _, !null, _ -> !null")
    @Nullable
    ItemButton addItem(boolean inPlayerInventory, int slot, @Nullable ItemStack itemStack, boolean enableAntiDupe);

    @Contract(pure = true)
    @NotNull
    Component getTitle();

    @Contract(pure = true)
    @NotNull Inventory getInventory();

    /**
     * @return the request this inventory was opened with, null before it is opened
     */
    @Contract(pure = true)
    @Nullable
    MenuOpenRequest getOpenRequest();

    @Contract(pure = true)
    int getPage();

    void removeItem(int slot);

    void removePlayerItem(int slot);

    void clearItem();

    @Contract(pure = true)
    @NotNull
    Map<Integer, ItemButton> getItems();

    @Contract(pure = true)
    @NotNull
    Map<Integer, ItemButton> getPlayerInventoryItems();

    @Contract(pure = true)
    boolean isDisableClick();

    void setDisableClick(boolean disableClick);

    @Contract(pure = true)
    boolean isDisablePlayerInventoryClick();

    void setDisablePlayerInventoryClick(boolean disablePlayerInventoryClick);

    void setPlayerTitleAnimation(PlayerTitleAnimation playerTitleAnimation);

    @Nullable
    PlayerTitleAnimation getPlayerTitleAnimation();

    void setTitleAnimation(TitleAnimation animation);

    TitleAnimation getTitleAnimation();

    void setClearInvType(ClearInvType clearInvType);

    ClearInvType getClearInvType();

    void setClickLimiterEnabled(boolean enabled);

    boolean isClickLimiterEnabled();

}
