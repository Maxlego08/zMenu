package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.enchantments.Enchantment;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An enchantment with its level; resolves to null when either part does not resolve.
 */
public final class ResolvableEnchantmentEntry implements Resolvable<AbstractMap.SimpleEntry<Enchantment, Integer>> {
    private final ResolvableEnchantment enchantment;
    private final ResolvableInt level;

    /**
     * Creates an entry.
     *
     * @param enchantment the enchantment
     * @param level       the level
     */
    public ResolvableEnchantmentEntry(@NotNull ResolvableEnchantment enchantment, @NotNull ResolvableInt level) {
        super();
        this.enchantment = enchantment;
        this.level = level;
    }

    @Override
    public @Nullable AbstractMap.SimpleEntry<Enchantment, Integer> resolve(@NotNull BuildContext context) {
        Enchantment ench = this.enchantment.resolve(context);
        Integer lvl = this.level.resolve(context);
        if (ench == null || lvl == null) return null;
        return new AbstractMap.SimpleEntry<>(ench, lvl);
    }


    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(String.valueOf(this.enchantment.serialize()), this.level.serialize());
        return map;
    }
}
