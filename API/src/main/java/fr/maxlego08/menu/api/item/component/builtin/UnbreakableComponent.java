package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code unbreakable} data component: the item never loses durability.
 */
@SuppressWarnings("unused")
public class UnbreakableComponent extends ItemComponent {
    private final ResolvableBoolean unbreakable;

    /**
     * Creates the component with a fixed value.
     *
     * @param unbreakable whether the item is unbreakable
     */
    public UnbreakableComponent(boolean unbreakable) {
        this.unbreakable = ResolvableBoolean.of(unbreakable);
    }

    /**
     * Creates the component.
     *
     * @param unbreakable whether the item is unbreakable
     */
    public UnbreakableComponent(ResolvableBoolean unbreakable) {
        this.unbreakable = unbreakable;
    }

    /**
     * Returns whether the item is unbreakable.
     *
     * @return the flag
     */
    public ResolvableBoolean getUnbreakable() {
        return this.unbreakable;
    }

    @Override
    public @Nullable Object serialize() {
        return this.unbreakable.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, unbreakable -> {
            if (unbreakable) {
                itemStack.setData(DataComponentTypes.UNBREAKABLE);
            } else {
                itemStack.unsetData(DataComponentTypes.UNBREAKABLE);
            }
        }, this.unbreakable);
    }
}
