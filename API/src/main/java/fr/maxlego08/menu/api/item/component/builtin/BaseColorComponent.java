package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code base_color} data component: the base dye color of a shield's banner.
 */
@SuppressWarnings("unused")
public class BaseColorComponent extends ItemComponent {
    private final @NotNull Resolvable<DyeColor> baseColorResolvable;

    /**
     * Creates the component.
     *
     * @param baseColorResolvable the base color, resolved when the item is built
     */
    public BaseColorComponent(@NotNull Resolvable<DyeColor> baseColorResolvable) {
        this.baseColorResolvable = baseColorResolvable;
    }

    /**
     * Returns the base color.
     *
     * @return the base color
     */
    public @NotNull Resolvable<DyeColor> getBaseColorResolvable() {
        return this.baseColorResolvable;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.baseColorResolvable, color -> itemStack.setData(DataComponentTypes.BASE_COLOR, color));
    }

    @Override
    public @Nullable Object serialize() {
        return this.baseColorResolvable.serialize();
    }
}
