package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.UseCooldownComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
@SinceVersion("1.21.3")
public class UseCooldownItemComponentLoader extends ItemComponentLoader {

    public UseCooldownItemComponentLoader(){
        super("use-cooldown");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;
        ResolvableFloat cooldownSeconds = this.asResolvableFloat(componentSection, "seconds");
        String cooldownGroupStr = componentSection.getString("cooldown-group");
        ResolvableNamespacedKey resolvableNamespacedKey = ResolvableNamespacedKey.autoOrNull(cooldownGroupStr);
        return new UseCooldownComponent(cooldownSeconds != null ? cooldownSeconds : ResolvableFloat.of(0), resolvableNamespacedKey);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        UseCooldown cooldown = itemStack.getData(DataComponentTypes.USE_COOLDOWN);
        if (cooldown == null) return null;
        NamespacedKey group = cooldown.cooldownGroup() == null ? null : NamespacedKey.fromString(cooldown.cooldownGroup().asString());
        return new UseCooldownComponent(ResolvableFloat.of(cooldown.seconds()), group == null ? null : ResolvableNamespacedKey.of(group));
    }
}
