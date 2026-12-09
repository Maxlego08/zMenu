package fr.maxlego08.menu.api.item.component.builtin.legacy;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.component.builtin.UnbreakableComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@link UnbreakableComponent} for servers without the Paper data component API: applied through {@code ItemMeta#setUnbreakable}.
 */
public class LegacyUnbreakableComponent extends UnbreakableComponent {

    /**
     * Creates the component.
     *
     * @param unbreakable whether the item is unbreakable
     */
    public LegacyUnbreakableComponent(ResolvableBoolean unbreakable) {
        super(unbreakable);
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) return;

        this.applyResolvable(context, itemMeta::setUnbreakable, this.getUnbreakable());

        itemStack.setItemMeta(itemMeta);
    }
}
