package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableProfileResolvable;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code profile} data component: the player profile (owner and skin) of a player head.
 */
public class ProfileComponent extends ItemComponent {
    private final @Nullable ResolvableProfileResolvable resolvable;

    /**
     * Creates the component.
     *
     * @param resolvable the profile, or {@code null} to leave the item unchanged
     */
    public ProfileComponent(@Nullable ResolvableProfileResolvable resolvable) {
        this.resolvable = resolvable;
    }

    /**
     * Returns the profile.
     *
     * @return the profile, or {@code null}
     */
    public @Nullable ResolvableProfileResolvable getProfile() {
        return this.resolvable;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.resolvable, resolved -> itemStack.setData(DataComponentTypes.PROFILE, resolved));
    }

    @Override
    public @Nullable Object serialize() {
        return this.resolvable == null ? null : this.resolvable.serialize();
    }
}
