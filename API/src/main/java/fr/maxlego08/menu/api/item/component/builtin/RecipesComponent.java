package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Sets the {@code recipes} data component: the recipes a knowledge book unlocks when used.
 */
@SuppressWarnings("unused")
public class RecipesComponent extends ItemComponent {
    private final @NotNull List<@Nullable ResolvableNamespacedKey> recipes;

    /**
     * Creates the component.
     *
     * @param recipes the recipe keys
     */
    public RecipesComponent(@NotNull List<@Nullable ResolvableNamespacedKey> recipes) {
        this.recipes = recipes;
    }

    /**
     * Returns the recipe keys.
     *
     * @return the recipe keys
     */
    public @NotNull List<@Nullable ResolvableNamespacedKey> getRecipes() {
        return this.recipes;
    }

    @Override
    public @Nullable Object serialize() {
        return Resolvable.serializeList(this.recipes);
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.recipes, recipes -> itemStack.setData(DataComponentTypes.RECIPES, new ArrayList<Key>(recipes)));
    }
}
