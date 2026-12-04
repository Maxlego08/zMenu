package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.command.NameSuggestions;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Optional;

import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.format;

/**
 * {@code /zm settings menu <menu>}: every setting a menu can change, with the value that applies to it and where the
 * value comes from (the menu's {@code settings} section, or the file of the plugin declaring the setting).
 */
public class CommandMenuSettingsMenu extends SubCommand<ZMenuPlugin> {

    private static final String MENU = "menu";

    public CommandMenuSettingsMenu(ZMenuPlugin plugin) {
        super(plugin, "menu");
        this.setPermission(Permission.ZMENU_SETTINGS_GET.getPermission());
        this.addRequiredArgument(Commands.argument(MENU, new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            NameSuggestions.suggestInventories(builder, plugin.getInventoryManager());
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        String name = commandDispatch.getArgument(MENU, String.class);
        Optional<Menu> found = this.plugin.getInventoryManager().findInventory(name);
        if (found.isEmpty()) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_UNKNOWN, new Placeholders().withRaw("name", name));
            return CommandResultType.FAILURE;
        }
        Menu menu = found.get();
        String menuName = menu.key().asString();
        if (!(menu instanceof ContainerMenu container)) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_NONE, new Placeholders().withRaw("menu", menuName));
            return CommandResultType.SUCCESS;
        }

        File file = menu.getFile();
        MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_HEADER, new Placeholders().withRaw("menu", menuName)
                .withRaw("file", file == null ? "-" : file.getName()));
        SettingsService service = this.plugin.getSettingsService();
        MenuSettings menuSettings = container.getSettings();
        for (Settings settings : service.all()) {
            String prefix = MenuSettingsSupport.prefix(settings);
            Component server = MessageUtils.component(Message.SETTINGS_COMMAND_MENU_FROM_SERVER,
                    new Placeholders().withRaw("file", settings.plugin().getName() + "/" + settings.schema().file()), sender);
            Component fromMenu = MessageUtils.component(Message.SETTINGS_COMMAND_MENU_FROM_MENU, new Placeholders(), sender);
            for (Setting<?> setting : settings.schema().settings()) {
                if (!setting.isMenuOverridable() || !service.canView(sender, settings, setting.category())) continue;
                Optional<?> own = menuSettings.get(setting);
                Object value = own.isPresent() ? own.get() : settings.get(setting);
                String path = prefix.isEmpty() ? setting.path() : prefix + "." + setting.path();
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_VALUE, new Placeholders().withRaw("path", path)
                        .withRaw("value", format(setting, value)).withComponent("source", own.isPresent() ? fromMenu : server));
            }
        }
        return CommandResultType.SUCCESS;
    }
}
