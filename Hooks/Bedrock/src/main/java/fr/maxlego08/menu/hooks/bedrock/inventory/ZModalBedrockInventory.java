package fr.maxlego08.menu.hooks.bedrock.inventory;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.bedrock.button.component.BasicBedrockComponentButton;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.response.ModalFormResponse;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ZModalBedrockInventory extends AbstractBedrockComponentInventory<ModalForm.Builder, ModalForm, ModalFormResponse, BasicBedrockComponentButton> {

    public ZModalBedrockInventory(MenuPlugin plugin, String fileName, String name, String content, List<BasicBedrockComponentButton> bodyButtons) {
        super(plugin, fileName, name, content, bodyButtons, BedrockType.MODAL);
    }

    @Override
    public ModalForm.Builder buildForm(@NotNull Player player, @NotNull MetaUpdater metaUpdater, @NotNull MenuView inventoryEngine) {
        Placeholders placeholders = this.createPlaceholders(player, inventoryEngine);
        List<BasicBedrockComponentButton> buttons = this.filterByViewRequirement(this.bodyButtons, player, inventoryEngine, placeholders);

        return ModalForm.builder()
                .content(TextService.legacy(this.contentTemplate, placeholders, player))
                .button1(text(buttons, 0, placeholders, player))
                .button2(text(buttons, 1, placeholders, player))
                .validResultHandler((form, responseData) -> {
                    placeholders.register("content", form.content());
                    int id = responseData.clickedButtonId();
                    if (id >= 0 && id < buttons.size()) buttons.get(id).onClick(player, inventoryEngine, id, placeholders);
                });
    }

    /**
     * The text of a button of the form, empty when a view requirement hides it: a modal form always shows two buttons,
     * and one with no button behind it does nothing.
     */
    private static String text(List<BasicBedrockComponentButton> buttons, int index, Placeholders placeholders, Player player) {
        return index < buttons.size() ? TextService.legacy(buttons.get(index).getTextTemplate(), placeholders, player) : "";
    }
}
