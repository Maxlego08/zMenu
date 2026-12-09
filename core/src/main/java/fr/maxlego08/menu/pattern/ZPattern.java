package fr.maxlego08.menu.pattern;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record ZPattern(String name, List<Button> buttons, int inventorySize, boolean enableMultiPage, @NotNull MenuSettings settings) implements Pattern {

    public ZPattern(String name, List<Button> buttons, int inventorySize, boolean enableMultiPage) {
        this(name, buttons, inventorySize, enableMultiPage, MenuSettings.EMPTY);
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section) {
        Pattern.super.serialize(section);
        if (!this.settings.isEmpty()) {
            MenuSettingsSupport.write(this.settings, section.createSection(MenuSettings.SECTION), MenuSettingsSupport.service());
        }
    }
}
