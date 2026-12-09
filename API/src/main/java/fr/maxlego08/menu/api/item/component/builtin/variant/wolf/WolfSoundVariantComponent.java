package fr.maxlego08.menu.api.item.component.builtin.variant.wolf;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code wolf/sound_variant} data component: the sound set of the wolf spawned from the item.
 */
public final class WolfSoundVariantComponent extends ItemComponent {
    private final ResolvableRegistryEntry<Wolf.SoundVariant> soundVariant;

    /**
     * Creates the component.
     *
     * @param soundVariant the wolf sound variant registry entry, resolved when the item is built
     */
    public WolfSoundVariantComponent(ResolvableRegistryEntry<Wolf.SoundVariant> soundVariant) {
        this.soundVariant = soundVariant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.soundVariant, resolvedSoundVariant -> itemStack.setData(DataComponentTypes.WOLF_SOUND_VARIANT, resolvedSoundVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.soundVariant.serialize();
    }
}
