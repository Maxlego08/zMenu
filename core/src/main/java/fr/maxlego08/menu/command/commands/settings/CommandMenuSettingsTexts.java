package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.settings.ZSettingsService;
import fr.maxlego08.menu.settings.ZSettingsTexts;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.List;
import java.util.Optional;


/**
 * {@code /zm settings texts export [settings]}: writes every text of the settings (every registered settings by
 * default) and every built-in message into {@code lang/<language>/settings-texts.yml}, for translators.
 */
public class CommandMenuSettingsTexts extends SubCommand<ZMenuPlugin> {

    public CommandMenuSettingsTexts(ZMenuPlugin plugin) {
        super(plugin, "texts");
        this.setPermission(Permission.ZMENU_SETTINGS_TEXTS.getPermission());
        this.addSubCommand(new Export(plugin));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        return CommandResultType.FAILURE;
    }

    private static final class Export extends SubCommand<ZMenuPlugin> {

        private Export(ZMenuPlugin plugin) {
            super(plugin, "export");
            this.setPermission(Permission.ZMENU_SETTINGS_TEXTS.getPermission());
            this.addOptionalArgument(SettingsCommands.settingsArgument(plugin));
        }

        @Override
        protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
            CommandSender sender = commandDispatch.getSender();
            String name = commandDispatch.getOptionalArgument(SettingsCommands.SETTINGS, String.class).orElse(null);
            List<Settings> exported;
            if (name == null) {
                exported = this.plugin.getSettingsService().all();
            } else {
                Optional<Settings> settings = CommandMenuSettings.find(this.plugin, name);
                if (settings.isEmpty()) {
                    MessageUtils.message(sender, Message.SETTINGS_COMMAND_UNKNOWN_SETTINGS, new Placeholders().withRaw("name", name).withRaw("known", ""));
                    return CommandResultType.FAILURE;
                }
                exported = List.of(settings.get());
            }
            ZSettingsTexts texts = ((ZSettingsService) this.plugin.getSettingsService()).texts();
            try {
                int count = texts.export(exported);
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_EXPORTED, new Placeholders().withNumber("count", count).withRaw("file", texts.file().getName()));
                return CommandResultType.SUCCESS;
            } catch (IOException exception) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_EXPORT_FAILED, new Placeholders().withRaw("file", texts.file().getName()).withRaw("reason", String.valueOf(exception.getMessage())));
                return CommandResultType.FAILURE;
            }
        }
    }
}
