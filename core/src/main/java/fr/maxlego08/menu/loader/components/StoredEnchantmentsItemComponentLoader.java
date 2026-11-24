package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.StoredEnchantmentsComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEnchantment;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEnchantmentEntry;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemEnchantments;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@AutoComponentLoader
public class StoredEnchantmentsItemComponentLoader extends ItemComponentLoader {

    public StoredEnchantmentsItemComponentLoader(){
        super("stored-enchantments");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;
        Map<String, Object> values = componentSection.getValues(false);
        List<ResolvableEnchantmentEntry> entries = new ArrayList<>();

        for (Map.Entry<String, Object> entry : values.entrySet()) {
            String enchantName = entry.getKey();
            Object levelObj = entry.getValue();

            ResolvableEnchantment enchantment = ResolvableEnchantment.autoOrNull(enchantName);
            if (enchantment == null) continue;

            ResolvableInt level;
            if (levelObj instanceof Number number) {
                level = ResolvableInt.of(number.intValue());
            } else if (levelObj instanceof String expr) {
                level = ResolvableInt.of(expr);
            } else {
                continue;
            }

            entries.add(new ResolvableEnchantmentEntry(enchantment, level));
        }

        if (entries.isEmpty()) return null;
        return new StoredEnchantmentsComponent(entries);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        ItemEnchantments enchantments = itemStack.getData(DataComponentTypes.STORED_ENCHANTMENTS);
        if (enchantments == null) return null;
        List<ResolvableEnchantmentEntry> entries = new ArrayList<>();
        enchantments.enchantments().forEach((enchantment, level) -> entries.add(new ResolvableEnchantmentEntry(ResolvableEnchantment.of(enchantment), ResolvableInt.of(level))));
        return new StoredEnchantmentsComponent(entries);
    }
}
