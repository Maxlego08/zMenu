package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsLoad;
import fr.maxlego08.menu.common.enums.Permission;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.escape;
import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.send;

/**
 * {@code /zm settings reload [settings]}: reads a settings file again (zMenu's by default), without reloading the menus.
 */
public class CommandMenuSettingsReload extends SubCommand<ZMenuPlugin> {

    public CommandMenuSettingsReload(ZMenuPlugin plugin) {
        super(plugin, "reload");
        this.setPermission(Permission.ZMENU_SETTINGS_RELOAD.getPermission());
        this.addOptionalArgument(SettingsCommands.settingsArgument(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        String name = commandDispatch.getOptionalArgument(SettingsCommands.SETTINGS, String.class).orElse(null);
        Optional<Settings> settings = CommandMenuSettings.find(this.plugin, name);
        if (settings.isEmpty()) {
            send(sender, "<red>No settings named " + escape(String.valueOf(name)) + ".");
            return CommandResultType.FAILURE;
        }
        SettingsLoad load;
        if (settings.get() == this.plugin.getZMenuSettings()) {
            this.plugin.reloadSettings();
            load = new SettingsLoad(settings.get().snapshot(), settings.get().problems());
        } else {
            load = settings.get().reload();
        }
        send(sender, "<green>" + escape(settings.get().plugin().getName() + "/" + settings.get().schema().file()) + " read again"
                + (load.problems().isEmpty() ? "." : ", <gold>" + load.problems().size() + " problem" + (load.problems().size() > 1 ? "s" : "") + ":"));
        for (SettingProblem problem : load.problems()) {
            send(sender, "<gold> - " + escape(problem.toString()));
        }
        return CommandResultType.SUCCESS;
    }
}
