package fr.maxlego08.menu.command.commands.players;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.players.DataManager;
import fr.maxlego08.menu.players.PlayerData;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.argument.OfflinePlayerArgument;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

public class CommandMenuPlayersRemove extends SubCommand<ZMenuPlugin> {

    public CommandMenuPlayersRemove(ZMenuPlugin plugin) {
        super(plugin, "remove", "r");
        this.setPermission(Permission.ZMENU_PLAYERS_REMOVE.getPermission());
        this.addRequiredArgument("player", new OfflinePlayerArgument());
        this.addRequiredArgument(Commands.argument("key", new NonSpaceStringArgumentType()).suggests((ctx, builder) -> {
            UUID targetId = ctx.getArgument("player", UUID.class);
            this.plugin.getDataManager().getKeys(targetId).stream().filter(entry -> entry.toLowerCase().startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        DataManager dataManager = commandDispatch.getPlugin().getDataManager();

        UUID targetId = commandDispatch.getArgument("player", UUID.class);
        String key = commandDispatch.getArgument("key", String.class);

        String playerName = commandDispatch.getArgument("player", OfflinePlayer.class).getName();
        PlayerDataCommands.whenLoaded(commandDispatch.getPlugin(), commandDispatch.getSender(), targetId, () -> {
            Optional<PlayerData> optional = dataManager.getPlayer(targetId);
            if (optional.isEmpty() || !optional.get().containsKey(key)) {
                MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_REMOVE_ERROR, Placeholders.raw("key", key));
                return;
            }
            optional.get().removeData(key);
            MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_REMOVE_SUCCESS, Placeholders.raw("key", key).withRaw("player", playerName));
        });
        return CommandResultType.SUCCESS;
    }
}
