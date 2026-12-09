package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Enchantable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code enchantable} data component: makes the item enchantable in an enchanting table with the given enchantability.
 */
@SuppressWarnings("unused")
public class EnchantableComponent extends ItemComponent {
    private final @NotNull ResolvableInt value;

    /**
     * Creates the component.
     *
     * @param value the enchantability; higher values give better enchantments
     */
    public EnchantableComponent(@NotNull ResolvableInt value) {
        this.value = value;
    }

    /**
     * Returns the enchantability.
     *
     * @return the enchantability
     */
    public @NotNull ResolvableInt getValue() {
        return this.value;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, value -> itemStack.setData(DataComponentTypes.ENCHANTABLE, Enchantable.enchantable(value)), this.value);
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("value", this.value.serialize());
        return map;
    }
}
