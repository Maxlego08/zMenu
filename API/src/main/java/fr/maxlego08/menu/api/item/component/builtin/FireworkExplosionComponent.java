package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableFireworkEffect;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code firework_explosion} data component: the explosion of a firework star.
 */
@SuppressWarnings("unused")
public class FireworkExplosionComponent extends ItemComponent {
    private final @NotNull ResolvableFireworkEffect effect;

    /**
     * Creates the component.
     *
     * @param effect the explosion effect
     */
    public FireworkExplosionComponent(@NotNull ResolvableFireworkEffect effect) {
        this.effect = effect;
    }

    /**
     * Returns the explosion effect.
     *
     * @return the effect
     */
    public @NotNull ResolvableFireworkEffect getEffect() {
        return this.effect;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.effect, effect -> itemStack.setData(DataComponentTypes.FIREWORK_EXPLOSION, effect));
    }

    @Override
    public @Nullable Object serialize() {
        return this.effect.serialize();
    }
}
