package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableComponent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Sets the {@code lore} data component: the description lines shown under the item name.
 */
public class LoreComponent extends ItemComponent {
    private final List<ResolvableComponent> lore;


    /**
     * Creates the component.
     *
     * @param lore the lines, rendered for the viewing player
     */
    public LoreComponent(@NotNull List<@NotNull ResolvableComponent> lore) {
        this.lore = lore;
    }

    /**
     * Returns the lore lines.
     *
     * @return the lines
     */
    public List<ResolvableComponent> getLore() {
        return this.lore;
    }

    @Override
    public @Nullable Object serialize() {
        return Resolvable.serializeList(this.lore);
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        ItemLore.Builder builder = ItemLore.lore();

        Resolvable.applyResolvable(context, this.lore, builder::addLines);

        itemStack.setData(DataComponentTypes.LORE, builder.build());
    }
}
