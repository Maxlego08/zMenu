package fr.maxlego08.menu.command.commands.dialogs;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.command.commands.settings.CommandMenuSettings;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;

/**
 * {@code /zm dialog config <settings> [player]}: the former config dialog command, kept for one release as an alias of
 * {@code /zm settings}.
 */
public class CommandDialogOpenConfig extends SubCommand<ZMenuPlugin> {

    public CommandDialogOpenConfig(ZMenuPlugin plugin) {
        super(plugin, "config");
        this.setPermission(Permission.ZMENU_OPEN_DIALOG_CONFIG.getPermission());
        this.addRequiredArgument(Commands.argument("plugin-name", new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            plugin.getSettingsService().all().stream().map(settings -> settings.key().asString())
                    .filter(key -> key.startsWith(remaining)).forEach(builder::suggest);
            return builder.buildFuture();
        }));
        this.addOptionalArgument("player", ArgumentTypes.player());
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        MessageUtils.message(commandDispatch.getSender(), Message.SETTINGS_COMMAND_DIALOG_CONFIG_REPLACED);
        String name = commandDispatch.getArgument("plugin-name", String.class);
        if (commandDispatch.hasArgument("player") && commandDispatch.resolvePlayer("player").isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.COMMAND_PLAYER_NOT_ONLINE);
            return CommandResultType.FAILURE;
        }
        Player targetPlayer = commandDispatch.resolvePlayer("player").orElse(commandDispatch.getSenderAsPlayer());
        if (targetPlayer == null) {
            MessageUtils.message(commandDispatch.getSender(), Message.SETTINGS_COMMAND_PLAYER_ONLY);
            return CommandResultType.FAILURE;
        }
        Optional<Settings> settings = CommandMenuSettings.find(this.plugin, name);
        if (settings.isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.SETTINGS_COMMAND_UNKNOWN_SETTINGS, new Placeholders().withRaw("name", name).withRaw("known", ""));
            return CommandResultType.FAILURE;
        }
        return CommandMenuSettings.open(this.plugin, commandDispatch.getSender(), targetPlayer, settings.get(), null)
                ? CommandResultType.SUCCESS : CommandResultType.FAILURE;
    }
}
