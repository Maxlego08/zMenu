package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.ListSettingType;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;


/**
 * {@code /zm settings set <settings> <setting> <value>}: changes one setting, checked like in the editor. For a list,
 * the entries are separated by {@code \n}; {@code add} and {@code remove} change one entry.
 */
public class CommandMenuSettingsSet extends SubCommand<ZMenuPlugin> {

    public CommandMenuSettingsSet(ZMenuPlugin plugin) {
        super(plugin, "set");
        this.setPermission(Permission.ZMENU_SETTINGS_SET.getPermission());
        this.addRequiredArgument(SettingsCommands.settingsArgument(plugin));
        this.addRequiredArgument(SettingsCommands.settingArgument(plugin));
        this.addRequiredArgument(SettingsCommands.valueArgument(plugin));
    }

    /**
     * @param text a value as typed in a command
     * @return the value as the setting reads it: {@code \n} typed as two characters is a line break
     */
    static String unescape(@NotNull String text) {
        return text.replace("\\n", "\n");
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        SettingsCommands.Target target = SettingsCommands.target(this.plugin, sender, commandDispatch.getArgument(SettingsCommands.SETTINGS, String.class),
                commandDispatch.getArgument(SettingsCommands.SETTING, String.class));
        if (target == null || target.setting() == null) {
            return CommandResultType.FAILURE;
        }
        String value = unescape(commandDispatch.getArgument(SettingsCommands.VALUE, String.class));
        SettingsTransaction transaction = target.settings().edit();
        SettingResult<?> result = transaction.setText(target.setting(), value);
        if (!result.isSuccess()) {
            result.problems().forEach(problem -> MessageUtils.message(sender, Message.SETTINGS_COMMAND_PROBLEM, new Placeholders().withRaw("path", target.setting().path()).withComponent("problem", SettingsCommands.text(this.plugin, sender, problem))));
            if (target.setting().type() instanceof ListSettingType<?>) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_LIST_HINT);
            }
            return CommandResultType.FAILURE;
        }
        SettingsCommands.commit(this.plugin, sender, transaction);
        return CommandResultType.SUCCESS;
    }
}
