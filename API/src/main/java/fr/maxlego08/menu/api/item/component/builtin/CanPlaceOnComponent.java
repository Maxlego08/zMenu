package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableBlockPredicate;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAdventurePredicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code can_place_on} data component: the blocks the item can be placed on in adventure mode.
 */
public final class CanPlaceOnComponent extends ItemComponent {
    private final List<ResolvableBlockPredicate> blockPredicates;

    /**
     * Creates the component.
     *
     * @param blockPredicates the predicates matching the blocks the item can be placed on
     */
    public CanPlaceOnComponent(List<ResolvableBlockPredicate> blockPredicates) {
        this.blockPredicates = blockPredicates;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        ItemAdventurePredicate.Builder builder = ItemAdventurePredicate.itemAdventurePredicate();

        Resolvable.applyResolvable(context, this.blockPredicates, builder::addPredicates);

        itemStack.setData(DataComponentTypes.CAN_PLACE_ON, builder.build());
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("blocks", Resolvable.serializeList(this.blockPredicates));
        return map;
    }
}
