package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.ListSettingType;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.common.enums.Permission;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.escape;
import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.send;

/**
 * {@code /zm settings add|remove <settings> <setting> <entry>}: adds an entry to a list setting, or removes it.
 */
public class CommandMenuSettingsListEntry extends SubCommand<ZMenuPlugin> {

    private final boolean add;

    public CommandMenuSettingsListEntry(ZMenuPlugin plugin, boolean add) {
        super(plugin, add ? "add" : "remove");
        this.add = add;
        this.setPermission(Permission.ZMENU_SETTINGS_SET.getPermission());
        this.addRequiredArgument(SettingsCommands.settingsArgument(plugin));
        this.addRequiredArgument(SettingsCommands.settingArgument(plugin));
        this.addRequiredArgument(SettingsCommands.valueArgument(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        SettingsCommands.Target target = SettingsCommands.target(this.plugin, sender, commandDispatch.getArgument(SettingsCommands.SETTINGS, String.class),
                commandDispatch.getArgument(SettingsCommands.SETTING, String.class));
        if (target == null || target.setting() == null) {
            return CommandResultType.FAILURE;
        }
        if (!(target.setting().type() instanceof ListSettingType<?>)) {
            send(sender, "<red>" + escape(target.setting().path()) + " is not a list: use set.");
            return CommandResultType.FAILURE;
        }
        String entry = commandDispatch.getArgument(SettingsCommands.VALUE, String.class);
        String problem = this.change(target.settings(), castList(target.setting()), entry, sender);
        if (problem != null) {
            send(sender, "<red>" + escape(target.setting().path()) + ": " + escape(problem));
            return CommandResultType.FAILURE;
        }
        return CommandResultType.SUCCESS;
    }

    @SuppressWarnings("unchecked")
    private static <E> Setting<List<E>> castList(Setting<?> setting) {
        return (Setting<List<E>>) setting;
    }

    private <E> String change(Settings settings, Setting<List<E>> setting, String text, CommandSender sender) {
        ListSettingType<E> type = (ListSettingType<E>) setting.type();
        SettingResult<E> element = type.elementType().parse(text.trim());
        if (!element.isSuccess()) {
            return String.join(", ", element.problems());
        }
        List<E> values = new ArrayList<>(settings.get(setting));
        if (this.add) {
            if (values.contains(element.value())) {
                return "already has " + text.trim();
            }
            values.add(element.value());
        } else if (!values.remove(element.value())) {
            return "has no " + text.trim();
        }
        SettingResult<List<E>> checked = setting.validate(List.copyOf(values));
        if (!checked.isSuccess()) {
            return String.join(", ", checked.problems());
        }
        SettingsTransaction transaction = settings.edit().set(setting, checked.value());
        SettingsCommands.commit(sender, transaction);
        return null;
    }
}
