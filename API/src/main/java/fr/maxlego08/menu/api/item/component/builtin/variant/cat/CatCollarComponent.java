package fr.maxlego08.menu.api.item.component.builtin.variant.cat;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableDyeColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code cat/collar} data component: the collar color of the cat spawned from the item.
 */
public final class CatCollarComponent extends ItemComponent {
    private final ResolvableDyeColor collarColor;

    /**
     * Creates the component.
     *
     * @param collarColor the collar color, resolved when the item is built
     */
    public CatCollarComponent(ResolvableDyeColor collarColor) {
        this.collarColor = collarColor;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.collarColor, resolvedCollarColor -> itemStack.setData(DataComponentTypes.CAT_COLLAR, resolvedCollarColor));
    }

    @Override
    public @Nullable Object serialize() {
        return this.collarColor.serialize();
    }
}
