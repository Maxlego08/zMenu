package fr.maxlego08.menu.button.loader;

import fr.maxlego08.menu.api.config.load.ButtonDefaults;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.zcore.logger.Logger;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.option.SwitchCaseButton;
import fr.maxlego08.menu.button.buttons.ZSwitchButton;
import fr.maxlego08.menu.loader.ZButtonLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;

@AutoButtonLoader
public class SwitchLoader extends ButtonLoader {

    private final MenuPlugin plugin;

    public SwitchLoader(MenuPlugin plugin) {
        super(plugin, "SWITCH");
        this.plugin = plugin;
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {

        var placeholder = configuration.getString(path + "key");
        var switchCaseButtons = new ArrayList<SwitchCaseButton>();
        var loader = new ZButtonLoader(this.plugin, defaultButtonValue.getFile(), defaultButtonValue.getInventorySize(), defaultButtonValue.getMatrix());
        var section = configuration.getConfigurationSection(path + "buttons.");

        if (section != null) {
            for (String key : section.getKeys(false)) {

                try {
                    var button = loader.load(ZLoadContext.of(this.plugin, this.plugin, defaultButtonValue.getFile(), configuration).at(path + "buttons." + key + ".").withButtonDefaults(ButtonDefaults.from(defaultButtonValue)), key);
                    switchCaseButtons.add(new SwitchCaseButton(key, button));
                } catch (InventoryException exception) {
                    Logger.error(exception);
                }
            }
        }

        return new ZSwitchButton(placeholder, switchCaseButtons);
    }
}
