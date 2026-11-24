package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.EnchantmentGlintOverrideComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class EnchantmentGlintOverrideItemComponentLoader extends ItemComponentLoader {

    public EnchantmentGlintOverrideItemComponentLoader(){
        super("enchantment-glint-override");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        ResolvableBoolean hasGlint = this.asResolvableBoolean(configuration, path);
        if (hasGlint != null) {
            return new EnchantmentGlintOverrideComponent(hasGlint);
        }
        return null;
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        Boolean hasGlint = itemStack.getData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
        return hasGlint == null ? null : new EnchantmentGlintOverrideComponent(ResolvableBoolean.of(hasGlint));
    }
}
