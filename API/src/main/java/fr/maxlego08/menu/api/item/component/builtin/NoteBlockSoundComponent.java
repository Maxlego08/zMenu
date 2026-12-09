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
 * Sets the {@code note_block_sound} data component: the sound a note block plays when this player head is placed on it.
 */
public class NoteBlockSoundComponent extends ItemComponent {
    private final ResolvableNamespacedKey resolvableNamespacedKey;

    /**
     * Creates the component.
     *
     * @param resolvableNamespacedKey the sound key, or {@code null} to leave the item unchanged
     */
    public NoteBlockSoundComponent(@Nullable ResolvableNamespacedKey resolvableNamespacedKey) {
        this.resolvableNamespacedKey = resolvableNamespacedKey;
    }

    /**
     * Returns the sound key.
     *
     * @return the sound key, or {@code null}
     */
    public @Nullable ResolvableNamespacedKey getNoteBlockSound() {
        return this.resolvableNamespacedKey;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.resolvableNamespacedKey, resolved -> itemStack.setData(DataComponentTypes.NOTE_BLOCK_SOUND, resolved));
    }

    @Override
    public @Nullable Object serialize() {
        return this.resolvableNamespacedKey == null ? null : this.resolvableNamespacedKey.serialize();
    }
}
