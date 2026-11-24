package fr.maxlego08.menu.dialog.inventory;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.dialog.inventory.ServerLinksDialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.dialog.option.ActionButtonRecord;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ZServerLinksDialogInventory extends AbstractButtonUtilsInventory implements ServerLinksDialogInventory {
    private ActionButtonRecord actionButton;
    private final int numberOfColumns;
    private final int buttonWidth = 100;

    public ZServerLinksDialogInventory(@NotNull MenuPlugin plugin, @NotNull String name, @NotNull String fileName, @NotNull String externalTitle, @Nullable ActionButtonRecord actionButton, int numberOfColumns) {
        super(plugin, name, fileName, externalTitle, DialogType.SERVER_LINKS);
        this.actionButton = actionButton;
        this.numberOfColumns = numberOfColumns;
    }

    @Override
    public void setExitActionButton(ActionButtonRecord actionButtonRecord) {
        this.actionButton = actionButtonRecord;
    }

    @Override
    public ActionButtonRecord getExitActionButton(@NotNull Player player) {
        return this.actionButton != null ? parsePlaceholders(this.actionButton, player) : null;
    }

    @Override
    public ActionButtonRecord getExitActionButton() {
        return this.actionButton;
    }

    @Override
    public Dialog buildDialog(@NotNull Player player, @NotNull MetaUpdater paperComponent, @NotNull InventoryEngine inventoryEngine, @NotNull Placeholders placeholders) {
        List<DialogBody> dialogBodiesForPlayer = this.getDialogBodiesForPlayer(player, paperComponent, placeholders);
        List<DialogInput> dialogInputsForPlayer = this.getDialogInputsForPlayer(player, paperComponent, placeholders);

        return Dialog.create(builder -> {
            builder.empty()
                    .type(io.papermc.paper.registry.data.dialog.type.DialogType.serverLinks(
                            this.exitOrBackButton(this.actionButton != null ? this.createActionButton(this.actionButton, dialogInputsForPlayer, paperComponent, placeholders, player, inventoryEngine, null) : null),
                            this.numberOfColumns,
                            this.buttonWidth
                    ))
                    .base(
                            this.createDialogBase(player, dialogBodiesForPlayer, dialogInputsForPlayer, placeholders)
                    );
        });
    }
}
