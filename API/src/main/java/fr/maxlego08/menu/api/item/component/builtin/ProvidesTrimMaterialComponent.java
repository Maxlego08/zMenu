package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code provides_trim_material} data component: the armor trim material the item provides in a smithing table.
 */
public class ProvidesTrimMaterialComponent extends ItemComponent {
    private final ResolvableRegistryEntry<TrimMaterial> trimMaterial;

    /**
     * Creates the component.
     *
     * @param trimMaterial the trim material, or {@code null} to leave the item unchanged
     */
    public ProvidesTrimMaterialComponent(@Nullable ResolvableRegistryEntry<TrimMaterial> trimMaterial) {
        this.trimMaterial = trimMaterial;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.trimMaterial, trimMaterial -> itemStack.setData(DataComponentTypes.PROVIDES_TRIM_MATERIAL, trimMaterial));
    }

    @Override
    public @Nullable Object serialize() {
        return this.trimMaterial == null ? null : this.trimMaterial.serialize();
    }
}
