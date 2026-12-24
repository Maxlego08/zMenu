package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.item.ItemStackSimilar;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * {@code type: tag} of an {@code open-with-item}: only the items zMenu gave open the menu, never by their look.
 */
public final class TagSimilar implements ItemStackSimilar {

    public static final String NAME = "tag";

    @Override
    public @NotNull String getName() {
        return NAME;
    }

    @Override
    public boolean isSimilar(@NotNull ItemStack itemStackA, @NotNull ItemStack itemStackB) {
        return false;
    }
}
