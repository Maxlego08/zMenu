package fr.maxlego08.menu.platform.v26_3.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.context.MenuItemStackContext;
import fr.maxlego08.menu.api.itemstack.ItemComponent;
import fr.maxlego08.menu.platform.v26_3.component.SignTextComponent;
import fr.maxlego08.menu.api.loader.ItemComponentLoader;
import fr.maxlego08.menu.api.utils.MetaUpdater;
import fr.maxlego08.menu.api.utils.resolvable.bukkit.ResolvableDyeColor;
import fr.maxlego08.menu.api.utils.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.utils.resolvable.paper.ResolvableComponent;
import fr.maxlego08.menu.zcore.logger.Logger;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SignText;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public abstract class SignTextItemComponentLoader extends ItemComponentLoader {

    private final SignTextComponent.Side side;
    private final MetaUpdater metaUpdater;

    protected SignTextItemComponentLoader(@NotNull String componentName, @NotNull SignTextComponent.Side side, @NotNull MenuPlugin plugin) {
        super(componentName);
        this.side = side;
        this.metaUpdater = plugin.getMetaUpdater();
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;

        List<String> lines = componentSection.getStringList("messages");
        if (lines.size() > SignTextComponent.LINES) {
            Logger.info("The " + this.getComponentName() + " component at " + path + " in " + file.getName() + " has more than " + SignTextComponent.LINES + " messages, the others are ignored.", Logger.LogType.WARNING);
            lines = lines.subList(0, SignTextComponent.LINES);
        }

        List<ResolvableComponent> messages = new ArrayList<>(lines.size());
        for (String line : lines) {
            messages.add(ResolvableComponent.auto(line, this.metaUpdater));
        }

        ResolvableDyeColor color = ResolvableDyeColor.autoOrNull(componentSection.get("color"));
        ResolvableBoolean hasGlowingText = this.asResolvableBoolean(componentSection, "has-glowing-text");

        return new SignTextComponent(this.side, messages, color, hasGlowingText);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        SignText signText = itemStack.getData(this.side == SignTextComponent.Side.FRONT ? DataComponentTypes.SIGN_TEXT_FRONT : DataComponentTypes.SIGN_TEXT_BACK);
        if (signText == null || signText.lines().size() > SignTextComponent.LINES) return null;

        List<ResolvableComponent> messages = new ArrayList<>(signText.lines().size());
        for (Component line : signText.lines()) {
            ResolvableComponent message = toResolvableComponent(line, this.metaUpdater);
            if (message == null) return null;
            messages.add(message);
        }

        return new SignTextComponent(this.side, messages, ResolvableDyeColor.of(signText.color()), ResolvableBoolean.of(signText.hasGlowingText()));
    }
}
