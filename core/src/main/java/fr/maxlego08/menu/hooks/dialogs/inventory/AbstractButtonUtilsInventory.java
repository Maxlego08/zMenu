package fr.maxlego08.menu.hooks.dialogs.inventory;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.dialogs.DialogButton;
import fr.maxlego08.menu.api.engine.InventoryEngine;
import fr.maxlego08.menu.api.enums.dialog.DialogType;
import fr.maxlego08.menu.api.utils.MetaUpdater;
import fr.maxlego08.menu.api.utils.Placeholders;
import fr.maxlego08.menu.api.utils.record.dialogs.ActionButtonRecord;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class AbstractButtonUtilsInventory extends AbstractDialogInventory {

    protected AbstractButtonUtilsInventory(@NotNull MenuPlugin plugin, @NotNull String name, @NotNull String fileName, @NotNull String externalTitle, DialogType dialogType) {
        super(plugin, name, fileName, externalTitle, dialogType);
    }

    protected List<ActionButton> createActionButtons(List<DialogInput> inputs, List<ActionButtonRecord> actionButtonRecords, @NotNull MetaUpdater paperComponent, @NotNull Placeholders placeholders, @NotNull Player player, @NotNull InventoryEngine inventoryEngine, @Nullable DialogButton<?> button) {
        List<ActionButton> actionButtons = new ArrayList<>();
        for (ActionButtonRecord actionButtonRecord : actionButtonRecords) {
            ActionButton actionButton = this.createActionButton(actionButtonRecord, inputs, paperComponent, placeholders, player, inventoryEngine, button);
            if (actionButton != null) {
                actionButtons.add(actionButton);
            }
        }
        return actionButtons;
    }

    protected ActionButton createActionButton(ActionButtonRecord actionButtonRecord, List<DialogInput> inputs, @NotNull MetaUpdater paperComponent, @NotNull Placeholders placeholders, @NotNull Player player, @NotNull InventoryEngine inventoryEngine, @Nullable DialogButton<?> button) {
        if (actionButtonRecord == null) {
            return null;
        }
        return ActionButton.create(actionButtonRecord.labelTemplate().render(placeholders.values(), player),
                actionButtonRecord.tooltipTemplate().render(placeholders.values(), player), actionButtonRecord.width(),
                actionButtonRecord.action().build(inputs, player, this.menuPlugin, inventoryEngine, button, placeholders));
    }

    /**
     * A copy of the button whose label and tooltip, as written, have PlaceholderAPI's placeholders replaced for the player.
     */
    protected static @NotNull ActionButtonRecord parsePlaceholders(@NotNull ActionButtonRecord actionButtonRecord, @NotNull Player player) {
        return actionButtonRecord.withLabel(parsePlaceholder(actionButtonRecord.labelTemplate().source(), player))
                .withTooltip(parsePlaceholder(actionButtonRecord.tooltipTemplate().source(), player));
    }

    private static @NotNull String parsePlaceholder(@NotNull String text, @NotNull Player player) {
        return text.isEmpty() ? "" : PlaceholderAPI.setPlaceholders(player, text);
    }

    /**
     * Returns the configured exit button, or, when there is none and this dialog is being built by a
     * {@code dialog_list}, the list's back button.
     */
    protected @Nullable ActionButton exitOrBackButton(@Nullable ActionButton exitButton) {
        return exitButton != null ? exitButton : DialogListBuildContext.currentBackButton();
    }
}
