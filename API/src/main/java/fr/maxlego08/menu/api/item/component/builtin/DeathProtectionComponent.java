package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.paper.PaperResolvableDeathProtection;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DeathProtectionComponent extends ItemComponent {
    private final PaperResolvableDeathProtection deathProtectionResolvable;

    public DeathProtectionComponent(@NotNull PaperResolvableDeathProtection deathProtectionResolvable) {
        this.deathProtectionResolvable = deathProtectionResolvable;
    }


    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.deathProtectionResolvable, resolved -> itemStack.setData(DataComponentTypes.DEATH_PROTECTION, resolved));
    }

    @Override
    public @Nullable Object serialize() {
        return this.deathProtectionResolvable.serialize();
    }
}
