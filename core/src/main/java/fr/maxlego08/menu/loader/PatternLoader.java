package fr.maxlego08.menu.loader;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.exception.InventoryButtonException;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.exception.InventorySizeException;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.pattern.ZPattern;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PatternLoader extends ZUtils implements Loader<Pattern> {

    private final ZMenuPlugin plugin;

    public PatternLoader(ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Pattern load(@NotNull LoadContext context) throws InventoryException {
        YamlConfiguration configuration = context.configuration();
        String path = context.path();

        File file = context.file();
        String name = configuration.getString("name");
        boolean enableMultiPage = configuration.getBoolean("enableMultiPage", configuration.getBoolean("enable-multi-page", false));

        if (configuration.getString("type", "INVENTORY").equalsIgnoreCase("button")) {
            return null;
        }

        if (name == null) {
            Logger.info("name is null for pattern " + file.getAbsolutePath(), Logger.LogType.ERROR);
            return null;
        }

        int size = configuration.getInt("size", 54);
        if (size % 9 != 0) {
            throw new InventorySizeException("Size " + size + " is not valid for inventory " + file.getAbsolutePath());
        }

        if (!configuration.contains("items") || !configuration.isConfigurationSection("items.")) {
            throw new InventoryButtonException(
                    "Impossible to find the list of buttons for the " + file.getAbsolutePath() + " pattern !");
        }

        Map<Character, List<Integer>> matrix = this.generateMatrix(configuration.getStringList("matrix"));
        if (!matrix.isEmpty()) size = this.getInventorySizeByMatrix(configuration.getStringList("matrix"));

        Loader<Button> loader = new ZButtonLoader(this.plugin, file, size, matrix);
        List<Button> buttons = new ArrayList<>();
        ConfigurationSection section = configuration.getConfigurationSection("items.");

        if (section != null) {
            for (String buttonPath : section.getKeys(false)) {
                buttons.add(loader.load(context.at("items." + buttonPath + ".")));
            }
        } else {
            if (Configuration.enableDebug) {
                Logger.info("items section was not found in " + file.getAbsolutePath(), Logger.LogType.ERROR);
            }
        }

        return new ZPattern(name, buttons, size, enableMultiPage, this.readSettings(configuration, file));
    }

    private MenuSettings readSettings(YamlConfiguration configuration, File file) throws InventoryException {
        ConfigurationSection section = configuration.getConfigurationSection(MenuSettings.SECTION);
        if (section == null) return MenuSettings.EMPTY;
        try {
            return MenuSettingsSupport.read(section, this.plugin.getSettingsService());
        } catch (IllegalArgumentException exception) {
            throw new InventoryException(exception.getMessage() + " in " + file.getAbsolutePath(), exception);
        }
    }
}
