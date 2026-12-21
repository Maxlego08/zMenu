package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code item_model} data component: the item model definition used to render the item.
 */
@SuppressWarnings("unused")
public class ItemModelComponent extends ItemComponent {
    private final @NotNull ResolvableNamespacedKey itemModel;

    /**
     * Creates the component from a key.
     *
     * @param itemModel the model key, such as {@code namespace:path}
     */
    public ItemModelComponent(@NotNull String itemModel) {
        this.itemModel = ResolvableNamespacedKey.of(itemModel);
    }

    /**
     * Creates the component.
     *
     * @param itemModel the model key
     */
    public ItemModelComponent(@NotNull ResolvableNamespacedKey itemModel) {
        this.itemModel = itemModel;
    }

    /**
     * Returns the model key.
     *
     * @return the model key
     */
    public @NotNull ResolvableNamespacedKey getItemModel() {
        return this.itemModel;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, itemModel -> itemStack.setData(DataComponentTypes.ITEM_MODEL, itemModel), this.itemModel);
    }

    @Override
    public @Nullable Object serialize() {
        return this.itemModel.serialize();
    }
}
