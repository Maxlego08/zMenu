package fr.maxlego08.menu.mechanics.onclick;

import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.click.ItemUse;
import fr.maxlego08.menu.click.ItemUseSource;
import fr.maxlego08.menu.click.ItemClick;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Finds the {@code on-click} mechanic of the custom item a player clicks with, by the id stored on the item.
 */
public final class OnClickSource implements ItemUseSource {

    private final CustomItemService itemService;

    public OnClickSource(@NotNull CustomItemService itemService) {
        this.itemService = itemService;
    }

    @Override
    public @Nullable ItemUse find(@NotNull ItemClick click) {
        Optional<String> itemId = this.itemService.getItemId(click.item());
        if (itemId.isEmpty()) return null;
        if (!(this.itemService.getMechanicFactory(OnClickMechanic.ID).orElse(null) instanceof OnClickMechanicFactory factory)) return null;
        OnClickMechanic mechanic = factory.getMechanic(itemId.get());
        return mechanic != null && click.isAcceptedBy(mechanic.getFilter()) ? mechanic : null;
    }
}
