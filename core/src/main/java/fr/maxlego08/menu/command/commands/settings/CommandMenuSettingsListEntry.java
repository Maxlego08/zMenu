package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.ListSettingType;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;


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
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_NOT_A_LIST, new Placeholders().withRaw("path", target.setting().path()));
            return CommandResultType.FAILURE;
        }
        String entry = commandDispatch.getArgument(SettingsCommands.VALUE, String.class).trim();
        return this.change(target.settings(), castList(target.setting()), entry, sender) ? CommandResultType.SUCCESS : CommandResultType.FAILURE;
    }

    @SuppressWarnings("unchecked")
    private static <E> Setting<List<E>> castList(Setting<?> setting) {
        return (Setting<List<E>>) setting;
    }

    private <E> boolean change(Settings settings, Setting<List<E>> setting, String text, CommandSender sender) {
        String path = setting.path();
        ListSettingType<E> type = (ListSettingType<E>) setting.type();
        SettingResult<E> element = type.elementType().parse(text);
        if (!element.isSuccess()) {
            element.problems().forEach(problem -> MessageUtils.message(sender, Message.SETTINGS_COMMAND_PROBLEM, new Placeholders().withRaw("path", path).withComponent("problem", SettingsCommands.text(this.plugin, sender, problem))));
            return false;
        }
        List<E> values = new ArrayList<>(settings.get(setting));
        if (this.add) {
            if (values.contains(element.value())) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_ALREADY_HAS, new Placeholders().withRaw("path", path).withRaw("value", text));
                return false;
            }
            values.add(element.value());
        } else if (!values.remove(element.value())) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_DOES_NOT_HAVE, new Placeholders().withRaw("path", path).withRaw("value", text));
            return false;
        }
        SettingResult<List<E>> checked = setting.validate(List.copyOf(values));
        if (!checked.isSuccess()) {
            checked.problems().forEach(problem -> MessageUtils.message(sender, Message.SETTINGS_COMMAND_PROBLEM, new Placeholders().withRaw("path", path).withComponent("problem", SettingsCommands.text(this.plugin, sender, problem))));
            return false;
        }
        SettingsCommands.commit(this.plugin, sender, settings.edit().set(setting, checked.value()));
        return true;
    }
}
