package fr.maxlego08.menu.api.item.component.builtin.variant.shulker;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableDyeColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ShulkerColorComponent extends ItemComponent {
    private final ResolvableDyeColor color;

    public ShulkerColorComponent(ResolvableDyeColor color) {
        this.color = color;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.color, resolvedColor -> itemStack.setData(DataComponentTypes.SHULKER_COLOR, resolvedColor));
    }

    @Override
    public @Nullable Object serialize() {
        return this.color.serialize();
    }
}
