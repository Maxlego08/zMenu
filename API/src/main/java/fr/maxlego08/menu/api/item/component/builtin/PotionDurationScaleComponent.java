package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("unused")
public class PotionDurationScaleComponent extends ItemComponent {
    private final @NotNull ResolvableFloat durationScale;

    public PotionDurationScaleComponent(@NotNull ResolvableFloat durationScale) {
        this.durationScale = durationScale;
    }

    public @NotNull ResolvableFloat getDurationScale() {
        return this.durationScale;
    }

    @Override
    public @Nullable Object serialize() {
        return this.durationScale.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Float resolvedDurationScale = Resolvable.resolve(context, this.durationScale);
        if (resolvedDurationScale != null) {
            itemStack.setData(DataComponentTypes.POTION_DURATION_SCALE, resolvedDurationScale);
        }
    }
}
