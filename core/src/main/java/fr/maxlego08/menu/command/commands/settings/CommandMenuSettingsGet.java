package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.common.enums.Permission;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.escape;
import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.format;
import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.send;

/**
 * {@code /zm settings get <settings> [setting]}: every value the sender may see, or the details of one setting.
 */
public class CommandMenuSettingsGet extends SubCommand<ZMenuPlugin> {

    public CommandMenuSettingsGet(ZMenuPlugin plugin) {
        super(plugin, "get");
        this.setPermission(Permission.ZMENU_SETTINGS_GET.getPermission());
        this.addRequiredArgument(SettingsCommands.settingsArgument(plugin));
        this.addOptionalArgument(SettingsCommands.settingArgument(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        String settingName = commandDispatch.getOptionalArgument(SettingsCommands.SETTING, String.class).orElse(null);
        SettingsCommands.Target target = SettingsCommands.target(this.plugin, sender, commandDispatch.getArgument(SettingsCommands.SETTINGS, String.class), settingName);
        if (target == null) {
            return CommandResultType.FAILURE;
        }
        if (target.setting() == null) {
            this.list(sender, target.settings());
        } else {
            this.details(sender, target.settings(), target.setting());
        }
        return CommandResultType.SUCCESS;
    }

    private void list(CommandSender sender, Settings settings) {
        send(sender, "<gold>" + escape(settings.key().asString()) + "</gold> <gray>(" + escape(settings.plugin().getName() + "/" + settings.schema().file()) + ")");
        List<SettingCategory> categories = new ArrayList<>(settings.schema().categories());
        categories.add(null);
        for (SettingCategory category : categories) {
            List<Setting<?>> shown = settings.schema().settings(category);
            if (shown.isEmpty() || !this.plugin.getSettingsService().canView(sender, settings, category)) {
                continue;
            }
            send(sender, "<yellow>" + (category == null ? "Other" : category.label()));
            for (Setting<?> setting : shown) {
                boolean problem = settings.problems().stream().anyMatch(found -> found.setting() == setting);
                send(sender, " <white>" + escape(setting.path()) + "</white> <gray>=</gray> " + format(setting, settings.get(setting))
                        + SettingsCommands.applyBadge(setting) + (problem ? " <gold>⚠" : ""));
            }
        }
    }

    private void details(CommandSender sender, Settings settings, Setting<?> setting) {
        send(sender, "<white>" + setting.label() + "</white> <dark_gray>" + escape(setting.path()));
        if (setting.description() != null) {
            send(sender, setting.description());
        }
        send(sender, "<gray>Value: <white>" + format(setting, settings.get(setting)) + "</white>, default: <white>" + format(setting, setting.defaultValue())
                + "</white>, type: " + escape(setting.type().id()) + SettingsCommands.applyBadge(setting) + (setting.isSensitive() ? " <red>[sensitive]" : ""));
        for (SettingProblem problem : settings.problems()) {
            if (problem.setting() == setting) {
                send(sender, "<gold>⚠ In the file: " + escape(problem.message()));
            }
        }
    }
}
