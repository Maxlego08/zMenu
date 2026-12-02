package fr.maxlego08.menu.command.commands.convert;

import fr.maxlego08.menu.api.text.Placeholders;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.loader.deluxemenu.DeluxeMenusConverter;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class CommandMenuConvertDeluxeMenus extends SubCommand<ZMenuPlugin> {

    public CommandMenuConvertDeluxeMenus(ZMenuPlugin plugin) {
        super(plugin, "deluxemenus", "dm");
        this.setPermission(Permission.ZMENU_CONVERT.getPermission());
        this.addOptionalArgument("menu", StringArgumentType.string());
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        ZMenuPlugin plugin = commandDispatch.getPlugin();
        CommandSender sender = commandDispatch.getSender();
        DeluxeMenusConverter converter = new DeluxeMenusConverter(plugin);
        String menuName = commandDispatch.getOptionalArgument("menu", String.class).orElse(null);

        List<File> menus;
        try {
            if (menuName == null) {
                menus = converter.findMenus();
            } else {
                File menu = converter.findMenu(menuName);
                menus = menu == null ? List.of() : List.of(menu);
            }
        } catch (IOException exception) {
            MessageUtils.sendText(sender, "<red>Cannot read the DeluxeMenus folder: %error%", Placeholders.raw("error", String.valueOf(exception.getMessage())));
            return CommandResultType.FAILURE;
        }

        if (menus.isEmpty()) {
            String text = menuName == null ? "<red>No menu was found in <white>%folder%" : "<red>No menu named %menu% was found in <white>%folder%";
            MessageUtils.sendText(sender, text, Placeholders.raw("menu", String.valueOf(menuName)).withRaw("folder", converter.getSourceFolder().getPath()));
            return CommandResultType.FAILURE;
        }

        int converted = 0;
        for (File menu : menus) {
            DeluxeMenusConverter.Result result = converter.convert(menu);
            if (result.isSuccess()) {
                converted++;
                String warnings = result.warnings().isEmpty() ? "" : " <yellow>(%warnings% not converted exactly, see the top of the file)";
                String command = result.commandFile() == null ? "" : " <gray>+ command";
                MessageUtils.sendText(sender, "<green>✔ <white>%menu% <gray>→ <white>%file%" + command + warnings, Placeholders.raw("menu", result.name())
                        .withRaw("file", converter.relative(result.inventoryFile())).withNumber("warnings", result.warnings().size()));
            } else {
                MessageUtils.sendText(sender, "<red>✘ <white>%menu%<gray>: <red>%error%", Placeholders.raw("menu", result.name()).withRaw("error", String.valueOf(result.error())));
            }
        }

        MessageUtils.sendText(sender, "<white>Converted <green>%converted%<white>/<green>%menus%<white> menus. Review them, then run <gray>/zm reload<white> to load them.",
                new Placeholders().withNumber("converted", converted).withNumber("menus", menus.size()));
        if (Bukkit.getPluginManager().isPluginEnabled("DeluxeMenus")) {
            MessageUtils.sendText(sender, "<yellow>DeluxeMenus is still enabled: disable it, or its open commands will conflict with the converted ones.");
        }
        return CommandResultType.SUCCESS;
    }
}
