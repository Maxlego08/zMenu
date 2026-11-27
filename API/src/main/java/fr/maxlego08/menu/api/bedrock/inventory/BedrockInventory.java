package fr.maxlego08.menu.api.bedrock.inventory;

import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.MetaUpdater;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.util.FormBuilder;
import org.geysermc.cumulus.response.FormResponse;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public interface BedrockInventory<B extends FormBuilder<B, F, R>, F extends Form, R extends FormResponse> extends Menu {
    B buildForm(@NotNull Player player, @NotNull MetaUpdater metaUpdater, @NotNull InventoryEngine inventoryEngine);

    InventoryReplacement getInventoryReplacement();

    List<Requirement> getRequirements();

    @NotNull
    BedrockType getBedrockType();

    /**
     * Bedrock forms have no translated names.
     */
    @Override
    default Map<String, String> getTranslatedNames() {
        return Map.of();
    }
}
