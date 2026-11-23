package fr.maxlego08.menu.api.inventory.dialog;

import fr.maxlego08.menu.api.Inventory;
import fr.maxlego08.menu.api.MenuItemStack;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.dialogs.BodyButton;
import fr.maxlego08.menu.api.button.dialogs.InputButton;
import fr.maxlego08.menu.api.engine.InventoryEngine;
import fr.maxlego08.menu.api.engine.InventoryResult;
import fr.maxlego08.menu.api.enums.dialog.DialogType;
import fr.maxlego08.menu.api.pattern.Pattern;
import fr.maxlego08.menu.api.utils.DialogFallback;
import fr.maxlego08.menu.api.utils.OpenWithItem;
import fr.maxlego08.menu.api.utils.PaperMetaUpdater;
import fr.maxlego08.menu.api.utils.Placeholders;
import fr.maxlego08.menu.api.utils.record.dialogs.ActionButtonRecord;
import io.papermc.paper.dialog.Dialog;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public interface DialogInventory extends Inventory {

    Dialog buildDialog(@NotNull Player player, @NotNull PaperMetaUpdater paperComponent, @NotNull InventoryEngine inventoryEngine, @NotNull Placeholders placeholders);

    @NotNull
    String getExternalTitle();

    boolean canCloseWithEscape();

    void setCanCloseWithEscape(boolean canCloseWithEscape);

    String getAfterAction();

    void setAfterAction(String afterAction);

    boolean isPause();

    void setPause(boolean pause);

    DialogType getDialogType();

    List<BodyButton> getBodyButtons();

    List<InputButton> getInputButtons();

    void setBodyButtons(List<BodyButton> bodyButtons);

    void setInputButtons(List<InputButton> inputButtons);

    List<BodyButton> getDialogBodies();

    List<BodyButton> getDialogBodies(Player player);

    List<InputButton> getDialogInputs();

    /**
     * Return the list of body buttons for a specific player with the view requirement applied
     * @param player the player to check
     * @return the list of body buttons
     */
    List<InputButton> getDialogInputs(Player player);

    /**
     * The inventory opened instead of this dialog when the player's client is below
     * Minecraft 1.21.6 and therefore cannot render dialogs.
     *
     * @return the configured fallback, or null if none was configured
     */
    @Nullable
    default DialogFallback getFallbackInventory() {
        return null;
    }

    /**
     * @param fallbackInventory the fallback inventory, may be null
     * @see #getFallbackInventory()
     */
    default void setFallbackInventory(@Nullable DialogFallback fallbackInventory) {
    }

    //TODO getOpenWithItem not implemented but need
    @Override
    default OpenWithItem getOpenWithItem() {
        return null;
    }

    /**
     * Set unUsed méthod of Inventory Interface, don't used in BedrockInventory
     *
     */

    @Override
    default Collection<Button> getButtons() {
        return Collections.emptyList();
    }

    @Override
    default Collection<Pattern> getPatterns() {
        return Collections.emptyList();
    }

    @Override
    default <T extends Button> List<T> getButtons(Class<T> type) {
        return Collections.emptyList();
    }

    @Override
    default int getMaxPage(Collection<Pattern> patterns, Player player, Object... objects) {
        return 1;
    }

    @Override
    default List<Button> sortButtons(int page, Object... objects) {
        return Collections.emptyList();
    }

    @Override
    default List<Button> sortPatterns(Pattern pattern, int page, Object... objects) {
        return Collections.emptyList();
    }

    @Override
    default InventoryResult openInventory(Player player, InventoryEngine InventoryEngine) {
        return null;
    }

    @Override
    default void postOpenInventory(Player player, InventoryEngine InventoryEngine) {}

    @Override
    default void closeInventory(Player player, InventoryEngine InventoryEngine) {}

    @Override
    default int getUpdateInterval() {
        return 0;
    }

    @Override
    default Map<String, String> getTranslatedNames() {
        return null;
    }
}
