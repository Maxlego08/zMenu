package fr.maxlego08.menu.api.bedrock.inventory;

import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.view.MenuView;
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

/**
 * A Bedrock form loaded from a file of the {@code bedrock} folder.
 *
 * @param <B> the form builder type
 * @param <F> the form type
 * @param <R> the form response type
 */
public interface BedrockInventory<B extends FormBuilder<B, F, R>, F extends Form, R extends FormResponse> extends Menu {
    /**
     * Builds the form for a player.
     *
     * @param player          the player
     * @param metaUpdater     the meta updater
     * @param inventoryEngine the view the form is opened in
     * @return the form builder, ready to be built and sent
     */
    B buildForm(@NotNull Player player, @NotNull MetaUpdater metaUpdater, @NotNull MenuView inventoryEngine);

    /**
     * Returns the Java inventory this form replaces for Bedrock players.
     *
     * @return the replacement settings, or null when it replaces none
     */
    InventoryReplacement getInventoryReplacement();

    /**
     * Returns the requirements checked before the form opens.
     *
     * @return the requirements
     */
    List<Requirement> getRequirements();

    /**
     * Returns the kind of form.
     *
     * @return the form type
     */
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
