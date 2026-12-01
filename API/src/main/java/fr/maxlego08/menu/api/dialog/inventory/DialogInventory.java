package fr.maxlego08.menu.api.dialog.inventory;

import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.dialog.button.InputButton;
import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import fr.maxlego08.menu.api.dialog.option.DialogFallback;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.DialogBase;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public interface DialogInventory extends Menu {

    Dialog buildDialog(@NotNull Player player, @NotNull MetaUpdater paperComponent, @NotNull MenuView inventoryEngine, @NotNull Placeholders placeholders);

    @NotNull
    String getExternalTitle();

    boolean canCloseWithEscape();

    void setCanCloseWithEscape(boolean canCloseWithEscape);

    String getAfterAction();

    void setAfterAction(String afterAction);

    /**
     * @return what the dialog does after a click, a fixed value or a placeholder resolved each time the dialog opens
     */
    @NotNull ResolvableEnum<DialogBase.DialogAfterAction> getAfterActionResolvable();

    void setAfterActionResolvable(@NotNull ResolvableEnum<DialogBase.DialogAfterAction> afterAction);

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

    /**
     * Dialogs have no translated names.
     */
    @Override
    default Map<String, String> getTranslatedNames() {
        return Map.of();
    }
}
