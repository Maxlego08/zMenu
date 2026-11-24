package fr.maxlego08.menu.inventory.setter;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.menu.type.ContainerInventory;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.option.ClearInvType;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.requirement.Requirement;
import net.kyori.adventure.key.Key;
import org.bukkit.event.inventory.InventoryType;

import java.io.File;
import java.util.List;
import java.util.Map;

public interface ContainerInventorySetter extends ContainerInventory {
    void setKey(Key key);

    void setType(InventoryType type);

    void setCancelItemPickup(boolean ItemPickupDisabled);

    void setFillItemStack(MenuItem fillItemStack);

    void setFillItemUseCache(boolean fillItemUseCache);

    void setUpdateInterval(int updateInterval);

    void setFile(File file);

    void setOpenRequirement(Requirement openRequirement);

    void setOpenWithItem(OpenWithItem openWithItem);

    void setTranslatedNames(Map<String, String> translatedNames);

    void setClearInventory(boolean clearInventory);

    void setPatterns(List<Pattern> patterns);

    void setTargetPlayerNamePlaceholder(String targetPlaceholder);

    void setOpenActions(List<Action> openActions);

    void setCloseActions(List<Action> closeActions);

    void setClickLimiterEnabled(boolean enabled);

    void setClearInvType(ClearInvType clearInvType);
}
