package fr.maxlego08.menu.hooks.bedrock.inventory;

import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.bedrock.button.input.BedrockInputButton;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.hooks.bedrock.AbstractBedrockInventory;
import fr.maxlego08.menu.hooks.bedrock.BedrockInputPlaceholders;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ZCustomBedrockInventory extends AbstractBedrockInventory<CustomForm.Builder, CustomForm, CustomFormResponse> {
    private final List<BedrockInputButton> bedrockInputButtons;

    public ZCustomBedrockInventory(MenuPlugin plugin, String fileName, String name, List<BedrockInputButton> bedrockInputButtons) {
        super(plugin, fileName, name, BedrockType.CUSTOM);
        this.bedrockInputButtons = bedrockInputButtons;
    }

    @Override
    public CustomForm.Builder buildForm(@NotNull Player player, @NotNull MetaUpdater metaUpdater, @NotNull MenuView inventoryEngine) {
        Placeholders placeholders = this.createPlaceholders(player, inventoryEngine);
        CustomForm.Builder builder = CustomForm.builder()
                .title(this.getLegacyTitle(player, inventoryEngine, placeholders));

        List<BedrockInputButton> visibleButtons = this.filterByViewRequirement(this.bedrockInputButtons, player, inventoryEngine, placeholders);
        List<BedrockInputButton> expandedButtons = new ArrayList<>();
        this.<Component, BedrockInputButton>renderButtons(visibleButtons, player, placeholders, expandedButtons, (button, context) -> {
            if (button.hasSpecialRender()) {
                button.onRender(context);
            } else {
                Component build = button.build(context);
                if (build != null) {
                    context.getContent().add(build);
                }
            }
        }).forEach(builder::component);

        builder.validResultHandler((form, responseData) -> {
            Placeholders submit = placeholders.child();
            for (int i = 0; i < expandedButtons.size(); i++) {
                BedrockInputButton input = expandedButtons.get(i);
                try {
                    Object rawValue = responseData.valueAt(i);
                    Component component = form.content().get(i);
                    BedrockInputPlaceholders.register(submit, input.getKey(), rawValue, component, input.choiceIds());
                } catch (Exception e) {
                    if (Configuration.enableDebug) {
                        Logger.info("Error processing input for button: " + input.getKey() + ". Error: " + e.getMessage());
                    }
                }
            }

            for (Requirement requirement : this.getRequirements()) {
                requirement.execute(this.menuPlugin.getInventoryManager().context(player, this, submit, MenuTrigger.BEDROCK));
            }
        });
        return builder;
    }
}
