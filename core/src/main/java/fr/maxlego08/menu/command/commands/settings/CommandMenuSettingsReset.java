package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.enums.Permission;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /zm settings reset <settings> <setting>}: puts a setting back to its default value.
 */
public class CommandMenuSettingsReset extends SubCommand<ZMenuPlugin> {

    public CommandMenuSettingsReset(ZMenuPlugin plugin) {
        super(plugin, "reset");
        this.setPermission(Permission.ZMENU_SETTINGS_SET.getPermission());
        this.addRequiredArgument(SettingsCommands.settingsArgument(plugin));
        this.addRequiredArgument(SettingsCommands.settingArgument(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        SettingsCommands.Target target = SettingsCommands.target(this.plugin, commandDispatch.getSender(),
                commandDispatch.getArgument(SettingsCommands.SETTINGS, String.class), commandDispatch.getArgument(SettingsCommands.SETTING, String.class));
        if (target == null || target.setting() == null) {
            return CommandResultType.FAILURE;
        }
        SettingsCommands.commit(this.plugin, commandDispatch.getSender(), target.settings().edit().reset(target.setting()));
        return CommandResultType.SUCCESS;
    }
}
