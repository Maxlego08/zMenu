package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableString;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code item_name} data component: the item's base name, which is not italic and cannot be changed in an anvil.
 * The text is read with legacy section color codes.
 */
@SuppressWarnings("unused")
public class ItemNameComponent extends ItemComponent {
    private final @NotNull ResolvableString itemName;

    /**
     * Creates the component.
     *
     * @param itemName the name, with legacy section color codes
     */
    public ItemNameComponent(@NotNull ResolvableString itemName) {
        this.itemName = itemName;
    }

    /**
     * Returns the name.
     *
     * @return the name
     */
    public @NotNull ResolvableString getItemName() {
        return this.itemName;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, itemName -> itemStack.setData(DataComponentTypes.ITEM_NAME, LegacyComponentSerializer.legacySection().deserialize(itemName)), this.itemName);
    }

    @Override
    public @Nullable Object serialize() {
        return this.itemName.serialize();
    }
}
