package fr.maxlego08.menu.command.commands.reload;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.configuration.Feature;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.cache.YamlFileCache;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CommandMenuReload extends SubCommand<ZMenuPlugin> {

    public CommandMenuReload(ZMenuPlugin plugin) {
        super(plugin, "reload", "rl");
        this.setPermission(Permission.ZMENU_RELOAD.getPermission());
        this.addSubCommand(new CommandMenuReloadCommand(plugin));
        this.addSubCommand(new CommandMenuReloadInventory(plugin));
        this.addSubCommand(new CommandMenuReloadConfig(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        MenuService inventoryManager = this.plugin.getInventoryManager();

        YamlFileCache.clearCache();
        OfflinePlayerCache.clearCache();
        this.plugin.getMetaUpdater().clearCache();

        this.plugin.loadGlobalPlaceholders();
        this.plugin.getMessageLoader().load();
        this.plugin.reloadSettings();
        this.plugin.warnChangedFeatures();
        this.plugin.updateHotReload();

        this.plugin.getMenuViewListener().close();
        PatternManager patternManager = this.plugin.getPatternManager();
        patternManager.loadActionsPatterns();
        patternManager.loadPatterns();
        this.plugin.getDupeAlertService().load();
        inventoryManager.getAnimationManager().loadAnimations();

        inventoryManager.loadInventories();

        CommandManager commandManager = this.plugin.getCommandManager();
        commandManager.loadCommands();

        if (this.plugin.isFeatureEnabled(Feature.CUSTOM_ITEMS)) {
            CustomItemService itemManager = this.plugin.getItemManager();
            itemManager.reloadCustomItems();
            for (Player player : this.plugin.getServer().getOnlinePlayers()) {
                this.plugin.getScheduler().runAtEntity(player, w -> itemManager.executeCheckInventoryItems(player));
            }
        }

        this.plugin.getInventoryManager().getOpenItems().reportCustomItems();

        this.plugin.getDataManager().loadDefaultValues();

        MessageUtils.message(commandDispatch.getSender(), Message.RELOAD, new Placeholders().withNumber("inventories", inventoryManager.getInventories(this.plugin).size()));

        return CommandResultType.SUCCESS;
    }
}
