package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code break_sound} data component: the sound played when the item breaks.
 */
public final class BreakSoundComponent extends ItemComponent {
    private final ResolvableNamespacedKey breakSound;

    /**
     * Creates the component.
     *
     * @param breakSound the key of the sound
     */
    public BreakSoundComponent(ResolvableNamespacedKey breakSound) {
        this.breakSound = breakSound;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.breakSound, (key) -> itemStack.setData(DataComponentTypes.BREAK_SOUND, key));
    }

    @Override
    public @Nullable Object serialize() {
        return this.breakSound.serialize();
    }
}
