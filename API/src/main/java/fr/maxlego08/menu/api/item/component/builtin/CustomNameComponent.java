package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableComponent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code custom_name} data component: the item's display name (italic by default, unlike {@link ItemNameComponent}).
 */
public class CustomNameComponent extends ItemComponent {
    private final ResolvableComponent customName;

    /**
     * Creates the component.
     *
     * @param customName the name, rendered for the viewing player
     */
    public CustomNameComponent(ResolvableComponent customName) {
        this.customName = customName;
    }

    /**
     * Returns the custom name.
     *
     * @return the name
     */
    public ResolvableComponent getCustomName() {
        return this.customName;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.customName, value -> {
            itemStack.setData(DataComponentTypes.CUSTOM_NAME, value);
        });
    }

    @Override
    public @Nullable Object serialize() {
        return this.customName.serialize();
    }
}
