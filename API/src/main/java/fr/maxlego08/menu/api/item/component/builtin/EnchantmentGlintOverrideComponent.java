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
 * Sets the {@code enchantment_glint_override} data component: forces the enchantment glint on or off, whatever the enchantments.
 */
@SuppressWarnings("unused")
public class EnchantmentGlintOverrideComponent extends ItemComponent {
    private final ResolvableBoolean hasGlint;

    /**
     * Creates the component with a fixed value.
     *
     * @param hasGlint {@code true} to show the glint, {@code false} to hide it
     */
    public EnchantmentGlintOverrideComponent(boolean hasGlint) {
        this.hasGlint = ResolvableBoolean.of(hasGlint);
    }

    /**
     * Creates the component.
     *
     * @param hasGlint {@code true} to show the glint, {@code false} to hide it
     */
    public EnchantmentGlintOverrideComponent(ResolvableBoolean hasGlint) {
        this.hasGlint = hasGlint;
    }

    /**
     * Returns whether the glint is shown.
     *
     * @return the glint override
     */
    public ResolvableBoolean hasGlint() {
        return this.hasGlint;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, hasGlint -> itemStack.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, hasGlint), this.hasGlint);
    }

    @Override
    public @Nullable Object serialize() {
        return this.hasGlint.serialize();
    }
}
