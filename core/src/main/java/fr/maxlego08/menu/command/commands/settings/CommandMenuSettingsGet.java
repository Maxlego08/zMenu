package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsTexts;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import net.kyori.adventure.text.Component;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static fr.maxlego08.menu.command.commands.settings.SettingsCommands.format;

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
        SettingsTexts texts = this.plugin.getSettingsService().texts();
        MessageUtils.message(sender, Message.SETTINGS_COMMAND_HEADER, new Placeholders().withRaw("settings", settings.key().asString()).withRaw("file", settings.plugin().getName() + "/" + settings.schema().file()));
        List<SettingCategory> categories = new ArrayList<>(settings.schema().categories());
        categories.add(null);
        for (SettingCategory category : categories) {
            List<Setting<?>> shown = settings.schema().settings(category);
            if (shown.isEmpty() || !this.plugin.getSettingsService().canView(sender, settings, category)) {
                continue;
            }
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_CATEGORY, new Placeholders().withFormatted("category", texts.label(settings, category)));
            for (Setting<?> setting : shown) {
                boolean problem = settings.problems().stream().anyMatch(found -> found.setting() == setting);
                Component badges = SettingsCommands.applyBadge(setting, sender).append(problem ? MessageUtils.component(Message.SETTINGS_COMMAND_FILE_PROBLEM_MARK, new Placeholders(), sender) : Component.empty());
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_VALUE, new Placeholders().withRaw("path", setting.path()).withRaw("value", format(setting, settings.get(setting))).withComponent("badges", badges));
            }
        }
    }

    private void details(CommandSender sender, Settings settings, Setting<?> setting) {
        SettingsTexts texts = this.plugin.getSettingsService().texts();
        MessageUtils.message(sender, Message.SETTINGS_COMMAND_DETAILS, new Placeholders().withFormatted("label", texts.label(settings, setting)).withRaw("path", setting.path()));
        String description = texts.description(settings, setting);
        if (description != null) {
            MessageUtils.sendText(sender, description);
        }
        Component badges = SettingsCommands.applyBadge(setting, sender).append(setting.isSensitive() ? MessageUtils.component(Message.SETTINGS_COMMAND_SENSITIVE, new Placeholders(), sender) : Component.empty());
        MessageUtils.message(sender, Message.SETTINGS_COMMAND_DETAILS_VALUE, new Placeholders().withRaw("value", format(setting, settings.get(setting))).withRaw("default", format(setting, setting.defaultValue())).withRaw("type", setting.type().id()).withComponent("badges", badges));
        if (setting.isMenuOverridable()) {
            int count = MenuSettingsSupport.countOverrides(this.plugin.getInventoryManager().getInventories(), setting);
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_MENUS, new Placeholders().withRaw("count", String.valueOf(count)));
        }
        for (SettingProblem problem : settings.problems()) {
            if (problem.setting() == setting) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_FILE_PROBLEM, new Placeholders().withComponent("problem", SettingsCommands.text(this.plugin, sender, problem.message())));
            }
        }
    }
}
