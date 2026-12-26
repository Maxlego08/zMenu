package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.MenuView;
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
import fr.maxlego08.menu.view.ShownMenus;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.Optional;

import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.format;

/**
 * {@code /zm settings menu [menu]}: every setting a menu can change, with the value that applies to it and where the
 * value comes from: the menu's {@code settings} section, one of its patterns, or the file of the plugin declaring the
 * setting. Without a menu, the menu the player has open.
 */
public class CommandMenuSettingsMenu extends SubCommand<ZMenuPlugin> {

    private static final String MENU = "menu";

    public CommandMenuSettingsMenu(ZMenuPlugin plugin) {
        super(plugin, "menu");
        this.setPermission(Permission.ZMENU_SETTINGS_GET.getPermission());
        this.addOptionalArgument(Commands.argument(MENU, new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            NameSuggestions.suggestInventories(builder, plugin.getInventoryManager());
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        String name = commandDispatch.getOptionalArgument(MENU, String.class).orElse(null);
        Menu menu;
        if (name == null) {
            menu = openMenu(sender);
            if (menu == null) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_NO_OPEN);
                return CommandResultType.FAILURE;
            }
        } else {
            Optional<Menu> found = this.plugin.getInventoryManager().findInventory(name);
            if (found.isEmpty()) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_UNKNOWN, new Placeholders().withRaw("name", name));
                return CommandResultType.FAILURE;
            }
            menu = found.get();
        }

        File file = menu.getFile();
        MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_HEADER, new Placeholders().withRaw("menu", menu.key().asString())
                .withRaw("file", file == null ? "-" : file.getName()));
        SettingsService service = this.plugin.getSettingsService();
        MenuSettings own = menu.getSettings();
        List<Pattern> patterns = menu instanceof ContainerMenu container ? List.copyOf(container.getPatterns()).reversed() : List.of();
        Component fromMenu = MessageUtils.component(Message.SETTINGS_COMMAND_MENU_FROM_MENU, new Placeholders(), sender);
        for (Settings settings : service.all()) {
            String prefix = MenuSettingsSupport.prefix(settings);
            Component server = MessageUtils.component(Message.SETTINGS_COMMAND_MENU_FROM_SERVER,
                    new Placeholders().withRaw("file", settings.plugin().getName() + "/" + settings.schema().file()), sender);
            for (Setting<?> setting : settings.schema().settings()) {
                if (!setting.isMenuOverridable() || !service.canView(sender, settings, setting.category())) continue;
                Object value;
                Component source;
                Optional<?> fromOwn = own.get(setting);
                Pattern pattern = patterns.stream().filter(candidate -> candidate.settings().get(setting).isPresent()).findFirst().orElse(null);
                if (fromOwn.isPresent()) {
                    value = fromOwn.get();
                    source = fromMenu;
                } else if (pattern != null) {
                    value = pattern.settings().get(setting).orElseThrow();
                    source = MessageUtils.component(Message.SETTINGS_COMMAND_MENU_FROM_PATTERN, new Placeholders().withRaw("pattern", pattern.name()), sender);
                } else {
                    value = settings.get(setting);
                    source = server;
                }
                String path = prefix.isEmpty() ? setting.path() : prefix + "." + setting.path();
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENU_VALUE, new Placeholders().withRaw("path", path)
                        .withRaw("value", format(setting, value)).withComponent("source", source));
            }
        }
        return CommandResultType.SUCCESS;
    }

    private static @Nullable Menu openMenu(CommandSender sender) {
        if (!(sender instanceof Player player)) return null;
        MenuView view = ShownMenus.of(player);
        return view == null ? null : view.getMenuInventory();
    }
}
