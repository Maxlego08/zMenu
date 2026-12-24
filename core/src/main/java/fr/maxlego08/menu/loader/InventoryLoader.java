package fr.maxlego08.menu.loader;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimationLoader;
import fr.maxlego08.menu.api.animation.title.TitleAnimationService;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.exception.InventorySizeException;
import fr.maxlego08.menu.api.exception.InventoryTypeException;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.FillItem;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.common.utils.TitleCentering;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.inventory.zinv.ZContainerMenuBuilder;
import fr.maxlego08.menu.itemstack.FullSimilar;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.click.RuleSimilar;
import fr.maxlego08.menu.click.TagSimilar;
import fr.maxlego08.menu.registry.ZRuleLoaderRegistry;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Reads a zMenu menu file into a {@link ContainerMenu}: zMenu's keys, then the keys of its {@link MenuType}, then the
 * ones of every {@link MenuOption}.
 */
public class InventoryLoader extends ZUtils implements Loader<Menu> {

    private static final List<Action> CLICK_ACTIONS = Arrays.stream(Action.values()).filter(action -> action != Action.PHYSICAL).toList();

    private final ZMenuPlugin plugin;
    private final @Nullable Key key;

    public InventoryLoader(ZMenuPlugin plugin) {
        this(plugin, null);
    }

    /**
     * @param key the key of the menu, null for the one of its file name
     */
    public InventoryLoader(ZMenuPlugin plugin, @Nullable Key key) {
        super();
        this.plugin = plugin;
        this.key = key;
    }

    @Override
    public Menu load(@NotNull LoadContext context) throws InventoryException {
        YamlConfiguration configuration = context.configuration();
        String path = context.path();
        File file = context.file();

        InventoryType inventoryType = this.readInventoryType(configuration, file);
        int size = this.readSize(configuration, inventoryType, file);

        Map<Character, List<Integer>> matrix = this.generateMatrix(configuration.getStringList("matrix"));
        if (!matrix.isEmpty()) size = this.getInventorySizeByMatrix(configuration.getStringList("matrix"));

        String menuTypeName = configuration.getString("menu-type");
        MenuType menuType = CoreRegistries.menuType(this.plugin, inventoryType, menuTypeName == null ? null : ZMenuKeys.parse(menuTypeName));
        if (menuType.inventoryType() != inventoryType) {
            throw new InventoryTypeException("The menu type " + menuType.key().asString() + " is shown in a " + menuType.inventoryType() + " inventory, not " + inventoryType + ", in " + file.getAbsolutePath());
        }

        ZContainerMenuBuilder builder = new ZContainerMenuBuilder(menuType, context.owner(), this.getFileNameWithoutExtension(file));
        if (this.key != null) builder.key(this.key);

        builder.name(this.readName(configuration))
                .centerName(this.readCenterName(configuration, path, inventoryType, file))
                .preventClose(configuration.getBoolean(path + "prevent-close", false))
                .size(size)
                .file(file)
                .buttons(this.loadButtons(context, size, matrix))
                .updateInterval(configuration.getInt(path + "update-interval", configuration.getInt(path + "updateInterval", 1000)))
                .clearInventory(configuration.getBoolean(path + "clear-inventory", configuration.getBoolean(path + "clearInventory", false)))
                .clearInventoryMode(this.readClearInventoryMode(configuration, file))
                .cancelItemPickup(configuration.getBoolean(path + "cancel-item-pickup", configuration.getBoolean(path + "cancelItemPickup", false)))
                .targetPlayerNamePlaceholder(configuration.getString(path + "target-player-name-placeholder", configuration.getString(path + "target_player_name_placeholder", "%player_name%")))
                .settings(this.readSettings(configuration, file))
                .replacement(this.readReplacement(configuration))
                .titleAnimation(this.loadTitleAnimation(configuration, file))
                .fillItem(this.loadFillItem(configuration, file))
                .patterns(this.loadPatterns(configuration))
                .openWithItem(this.loadOpenWithItem(configuration, file))
                .openRequirement(this.loadOpenRequirement(configuration, file))
                .openActions(this.plugin.getButtonManager().loadActions(configuration, "open-actions", file))
                .closeActions(this.plugin.getButtonManager().loadActions(configuration, "close-actions", file))
                .translatedNames(MenuItemStackLoader.getTranslatedName(configuration, path));

        menuType.load(context, builder);
        for (MenuOption option : this.plugin.getInventoryManager().getRegistries().registry(Registries.MENU_OPTION)) {
            option.load(context, builder);
        }

        ContainerMenu menu = builder.build();
        this.warnWithoutExit(menu, file);
        return menu;
    }

    private void warnWithoutExit(ContainerMenu menu, File file) {
        if (!menu.isPreventClose() || MenuExits.canClose(menu.getButtons())) return;
        if (menu.getPatterns().stream().anyMatch(pattern -> MenuExits.canClose(pattern.buttons()))) return;
        Logger.info("prevent-close is on in " + file.getAbsolutePath() + " but nothing in the menu closes it: add a button with a close, back or inventory action", Logger.LogType.WARNING);
    }

    private String readName(YamlConfiguration configuration) {
        Object nameObject = configuration.get("name", configuration.get("title"));
        if (nameObject instanceof List<?> list) {
            return String.join("", list.stream().map(String::valueOf).toList());
        }
        return nameObject instanceof String string ? string : "";
    }

    private boolean readCenterName(YamlConfiguration configuration, String path, InventoryType inventoryType, File file) {
        boolean centerName = configuration.getBoolean(path + "center-name", false);
        if (centerName && !TitleCentering.supports(inventoryType)) {
            Logger.info("center-name does nothing in " + file.getAbsolutePath() + ": the game places the title of a " + inventoryType + " inventory itself", Logger.LogType.WARNING);
        }
        return centerName;
    }

    private InventoryType readInventoryType(YamlConfiguration configuration, File file) throws InventoryTypeException {
        String nameType = configuration.getString("type", "CHEST").toUpperCase(Locale.ROOT);
        InventoryType inventoryType;
        try {
            inventoryType = InventoryType.valueOf(nameType);
        } catch (IllegalArgumentException exception) {
            throw new InventoryTypeException("Type Inventory " + nameType + " is not valid for inventory " + file.getAbsolutePath());
        }
        if (inventoryType == InventoryType.CRAFTING || inventoryType == InventoryType.PLAYER) {
            throw new InventoryTypeException("Type Inventory " + nameType + " can't use for the moment for inventory " + file.getAbsolutePath());
        }
        return inventoryType;
    }

    private int readSize(YamlConfiguration configuration, InventoryType inventoryType, File file) throws InventorySizeException {
        if (inventoryType != InventoryType.CHEST) return inventoryType.getDefaultSize();

        int size = configuration.getInt("size", 54);
        if (size % 9 != 0) {
            int closestMultiple = (size / 9) * 9;
            int nextMultiple = closestMultiple + 9;
            int closest = (size - closestMultiple < nextMultiple - size) ? closestMultiple : nextMultiple;
            throw new InventorySizeException("Size " + size + " is not valid for inventory " + file.getAbsolutePath() + " because it's not a multiple of 9. The closest valid size would be " + closest);
        }
        if (size < 9 || size > 54) {
            throw new InventorySizeException("Size " + size + " is not valid for inventory " + file.getAbsolutePath() + " because a chest inventory must be between 9 and 54.");
        }
        return size;
    }

    private List<Button> loadButtons(LoadContext context, int size, Map<Character, List<Integer>> matrix) {
        YamlConfiguration configuration = context.configuration();
        File file = context.file();
        List<Button> buttons = new ArrayList<>();
        Loader<Button> loader = new ZButtonLoader(this.plugin, file, size, matrix, this.loadActionPatterns(configuration));

        ConfigurationSection section = configuration.getConfigurationSection("items.");
        if (section == null) {
            if (Configuration.enableDebug) {
                Logger.info("items section was not found in " + file.getAbsolutePath(), Logger.LogType.ERROR);
            }
            return buttons;
        }

        for (String buttonPath : section.getKeys(false)) {
            try {
                buttons.add(loader.load(context.at("items." + buttonPath + ".")));
            } catch (Exception exception) {
                Logger.info("Error while loading button " + buttonPath + " in " + file.getAbsolutePath() + ": " + exception.getMessage(), Logger.LogType.ERROR);
                if (Configuration.enableDebug) Logger.error(exception);
            }
        }
        return buttons;
    }

    private ClearInventoryMode readClearInventoryMode(YamlConfiguration configuration, File file) {
        String value = configuration.getString("clear-inventory-type");
        if (value == null || value.isBlank()) return ClearInventoryMode.DEFAULT;
        try {
            return this.plugin.getInventoryManager().getRegistries().registry(Registries.CLEAR_INVENTORY_MODE)
                    .get(ClearInventoryMode.parseKey(value))
                    .orElseGet(() -> {
                        if (Configuration.enableDebug) {
                            Logger.info("Clear inventory type " + value + " is not registered, " + file.getAbsolutePath() + " uses the default", Logger.LogType.ERROR);
                        }
                        return ClearInventoryMode.DEFAULT;
                    });
        } catch (IllegalArgumentException exception) {
            Logger.info("Clear inventory type " + value + " is not a valid key in " + file.getAbsolutePath(), Logger.LogType.ERROR);
            return ClearInventoryMode.DEFAULT;
        }
    }

    private @NotNull MenuSettings readSettings(YamlConfiguration configuration, File file) throws InventoryException {
        ConfigurationSection section = configuration.getConfigurationSection(MenuSettings.SECTION);
        try {
            MenuSettings settings = section == null ? MenuSettings.EMPTY : MenuSettingsSupport.read(section, this.plugin.getSettingsService());
            return this.readLegacyClickLimiter(configuration, file, settings);
        } catch (IllegalArgumentException exception) {
            throw new InventoryException(exception.getMessage() + " in " + file.getAbsolutePath(), exception);
        }
    }

    /**
     * Reads the key {@code click-limiter-enabled} of the menus written before 1.2.0.0: {@code false} turns the packet
     * click limiter off for the menu, unless its {@code settings} already set it.
     */
    private @NotNull MenuSettings readLegacyClickLimiter(YamlConfiguration configuration, File file, MenuSettings settings) {
        if (!configuration.isSet("click-limiter-enabled")) return settings;
        Logger.info("The key click-limiter-enabled of " + file.getAbsolutePath() + " is replaced by "
                + MenuSettings.SECTION + "." + ZMenuSettings.PACKET_CLICK_LIMITER.path() + ", see MIGRATION.md", Logger.LogType.WARNING);
        if (configuration.getBoolean("click-limiter-enabled") || settings.get(ZMenuSettings.PACKET_CLICK_LIMITER).isPresent()) return settings;
        return settings.with(ZMenuSettings.PACKET_CLICK_LIMITER, false);
    }

    private @Nullable InventoryReplacement readReplacement(YamlConfiguration configuration) {
        ConfigurationSection section = configuration.getConfigurationSection("inventory-replacement");
        return section == null ? null : InventoryReplacement.deserialize(section);
    }

    private @Nullable FillItem loadFillItem(YamlConfiguration configuration, File file) {
        String loadString = configuration.contains("fillItem") ? "fillItem" : configuration.contains("fill-item") ? "fill-item" : null;
        if (loadString == null) return null;
        try {
            MenuItem item = new MenuItemStackLoader(this.plugin.getInventoryManager()).load(ZLoadContext.of(this.plugin, this.plugin, file, configuration).at(loadString + "."));
            return new FillItem(item, configuration.getBoolean(loadString + ".use-cache", configuration.getBoolean(loadString + ".useCache", true)));
        } catch (Exception exception) {
            Logger.info("Unable to load the fill item of " + file.getAbsolutePath() + ": " + exception.getMessage(), Logger.LogType.ERROR);
            return null;
        }
    }

    private List<Pattern> loadPatterns(YamlConfiguration configuration) {
        PatternManager patternManager = this.plugin.getPatternManager();
        List<Pattern> patterns = new ArrayList<>();
        for (String patternName : configuration.getStringList("patterns")) {
            patternManager.getPattern(patternName).ifPresent(patterns::add);
        }
        return patterns;
    }

    private List<ActionPattern> loadActionPatterns(YamlConfiguration configuration) {
        PatternManager patternManager = this.plugin.getPatternManager();
        List<ActionPattern> actionPatterns = new ArrayList<>();
        for (String patternName : configuration.getStringList("action-patterns")) {
            patternManager.getActionPattern(patternName).ifPresent(actionPatterns::add);
        }
        return actionPatterns;
    }

    /**
     * Reads the {@code open-with-item} section: the {@code item} that opens the menu when used, the {@code actions}
     * (Bukkit click actions) that count, the {@code type} of comparison ({@code full} by default, see
     * {@link FullSimilar}), {@code convert}, {@code usable} and {@code live-text}.
     */
    private @Nullable OpenWithItem loadOpenWithItem(YamlConfiguration configuration, File file) {
        String loadString = configuration.contains("openWithItem") ? "openWithItem" : configuration.contains("open-with-item") ? "open-with-item" : null;
        if (loadString == null) return null;
        try {
            MenuItem loadedItem = new MenuItemStackLoader(this.plugin.getInventoryManager()).load(ZLoadContext.of(this.plugin, this.plugin, file, configuration).at(loadString + ".item."));

            List<String> actionStrings = configuration.getStringList(loadString + ".actions");
            List<Action> actions = new ArrayList<>(actionStrings.size());
            for (String string : actionStrings) {
                try {
                    Action action = Action.valueOf(string.toUpperCase(Locale.ROOT));
                    if (action == Action.PHYSICAL) {
                        Logger.info("Action PHYSICAL at " + loadString + ".actions in " + file.getAbsolutePath() + " does nothing: walking on a block is not a click with an item", Logger.LogType.WARNING);
                        continue;
                    }
                    actions.add(action);
                } catch (IllegalArgumentException exception) {
                    Logger.info("Action " + string + " is not valid at " + loadString + ".actions in " + file.getAbsolutePath()
                            + ", expected one of " + CLICK_ACTIONS, Logger.LogType.ERROR);
                }
            }
            if (actions.isEmpty()) {
                Logger.info("No click opens the menu with its item: " + loadString + ".actions in " + file.getAbsolutePath() + " needs at least one of " + CLICK_ACTIONS, Logger.LogType.WARNING);
            }

            return new OpenWithItem(loadedItem, actions, this.loadOpenItemType(configuration, file, loadString),
                    configuration.getBoolean(loadString + ".convert", true), configuration.getBoolean(loadString + ".usable", false),
                    configuration.getBoolean(loadString + ".live-text", true));
        } catch (Exception exception) {
            Logger.info("Unable to load the open with item of " + file.getAbsolutePath() + ": " + exception.getMessage(), Logger.LogType.ERROR);
            return null;
        }
    }

    /**
     * Reads how an item without the tag of zMenu is recognised: {@code tag} for never, {@code rule} with a {@code rule}
     * section, or an {@link ItemStackSimilar} of the registry.
     */
    private ItemStackSimilar loadOpenItemType(YamlConfiguration configuration, File file, String loadString) {
        String type = configuration.getString(loadString + ".type", "full");
        if (type.equalsIgnoreCase(TagSimilar.NAME)) return new TagSimilar();
        if (type.equalsIgnoreCase(RuleSimilar.NAME)) {
            ConfigurationSection section = configuration.getConfigurationSection(loadString + ".rule");
            Rule rule = section == null ? null : ZRuleLoaderRegistry.loadRule(section.getValues(true));
            if (rule != null && rule.isValid()) return new RuleSimilar(rule);
            Logger.info("The rule at " + loadString + ".rule in " + file.getAbsolutePath() + " is missing or invalid: only the items given by zMenu open the menu", Logger.LogType.WARNING);
            return new TagSimilar();
        }
        return this.plugin.getItemStackService().getVerification(type).orElseGet(() -> {
            Stream<String> names = this.plugin.getInventoryManager().getRegistries().registry(Registries.ITEM_VERIFICATION).stream().map(ItemStackSimilar::getName);
            Logger.info("Unknown type " + type + " at " + loadString + ".type in " + file.getAbsolutePath() + ", using full. Available types: "
                    + Stream.concat(names, Stream.of(RuleSimilar.NAME, TagSimilar.NAME)).sorted().toList(), Logger.LogType.WARNING);
            return new FullSimilar();
        });
    }

    private @Nullable Requirement loadOpenRequirement(YamlConfiguration configuration, File file) throws InventoryException {
        String loadString = configuration.contains("open_requirement") ? "open_requirement" : configuration.contains("open-requirement") ? "open-requirement" : null;
        if (loadString == null || !configuration.isConfigurationSection(loadString + ".")) return null;
        return new RequirementLoader(this.plugin).load(ZLoadContext.of(this.plugin, this.plugin, file, configuration).at(loadString + "."));
    }

    private @Nullable TitleAnimation loadTitleAnimation(YamlConfiguration configuration, File file) throws InventoryException {
        if (!configuration.isConfigurationSection("title-animation")) return null;

        String titleAnimationPath = "title-animation.";
        String pluginName = configuration.getString(titleAnimationPath + "plugin");
        TitleAnimationService titleAnimationManager = this.plugin.getTitleAnimationManager();
        Optional<TitleAnimationLoader> titleAnimationLoader = pluginName == null
                ? titleAnimationManager.getFirstLoader()
                : this.plugin.getInventoryManager().getRegistries().registry(Registries.TITLE_ANIMATION).get(ZMenuKeys.parse(pluginName));
        if (titleAnimationLoader.isEmpty()) {
            Logger.info("The title animation of " + file.getName() + " was ignored: no title animation provider " + (pluginName == null ? "is registered" : "named '" + pluginName + "' is registered (is PacketEvents installed?)") + ".", Logger.LogType.WARNING);
            return null;
        }
        return titleAnimationLoader.get().load(ZLoadContext.of(this.plugin, this.plugin, file, configuration).at(titleAnimationPath));
    }
}
