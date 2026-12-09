package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code rarity} data component: the rarity, which gives the default color of the item name.
 */
@SuppressWarnings("unused")
public class RarityComponent extends ItemComponent {

    private final @Nullable ResolvableEnum<ItemRarity> rarity;

    /**
     * Creates the component.
     *
     * @param rarity the rarity, or {@code null} to leave the item unchanged
     */
    public RarityComponent(@Nullable ResolvableEnum<ItemRarity> rarity) {
        this.rarity = rarity;
    }

    /**
     * Returns the rarity.
     *
     * @return the rarity, or {@code null}
     */
    public @Nullable ResolvableEnum<ItemRarity> getRarity() {
        return this.rarity;
    }

    @Override
    public @Nullable Object serialize() {
        return this.rarity == null ? null : this.rarity.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, rarity -> itemStack.setData(DataComponentTypes.RARITY, rarity), this.rarity);
    }

}
