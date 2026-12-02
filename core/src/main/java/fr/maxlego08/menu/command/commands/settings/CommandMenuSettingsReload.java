package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsLoad;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.settings.ZSettingsService;
import net.kyori.adventure.text.Component;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;


/**
 * {@code /zm settings reload [settings]}: reads a settings file again (zMenu's by default) and
 * {@code lang/<language>/settings-texts.yml}, without reloading the menus.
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
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_UNKNOWN_SETTINGS, new Placeholders().withRaw("name", String.valueOf(name)).withRaw("known", ""));
            return CommandResultType.FAILURE;
        }
        SettingsLoad load;
        if (settings.get() == this.plugin.getZMenuSettings()) {
            this.plugin.reloadSettings();
            load = new SettingsLoad(settings.get().snapshot(), settings.get().problems());
        } else {
            load = settings.get().reload();
            ((ZSettingsService) this.plugin.getSettingsService()).reloadTexts();
        }
        String file = settings.get().plugin().getName() + "/" + settings.get().schema().file();
        if (load.problems().isEmpty()) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_RELOADED, new Placeholders().withRaw("file", file));
        } else {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_RELOADED_PROBLEMS, new Placeholders().withRaw("file", file).withNumber("count", load.problems().size()));
        }
        for (SettingProblem problem : load.problems()) {
            Component text = SettingsCommands.text(this.plugin, sender, problem.message());
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_RELOAD_PROBLEM, new Placeholders().withComponent("problem", problem.setting() == null ? text : Component.text(problem.setting().path() + ": ").append(text)));
        }
        return CommandResultType.SUCCESS;
    }
}
