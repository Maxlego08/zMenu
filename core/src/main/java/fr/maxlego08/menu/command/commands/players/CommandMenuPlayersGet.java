package fr.maxlego08.menu.command.commands.players;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.players.Data;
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
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

public class CommandMenuPlayersGet extends SubCommand<ZMenuPlugin> {

    public CommandMenuPlayersGet(ZMenuPlugin plugin) {
        super(plugin, "get");
        this.setPermission(Permission.ZMENU_PLAYERS_GET.getPermission());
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

        PlayerDataCommands.whenLoaded(commandDispatch.getPlugin(), commandDispatch.getSender(), targetId, () -> {
            Optional<PlayerData> optional = dataManager.getPlayer(targetId);
            Optional<Data> optionalData = optional.flatMap(playerData -> playerData.getData(key));
            if (optionalData.isEmpty()) {
                MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_GET_ERROR, Placeholders.raw("key", key));
                return;
            }

            Data data = optionalData.get();
            MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_GET_SUCCESS, Placeholders.raw("value", String.valueOf(data.getValue())).withRaw("key", data.getKey()).withNumber("expiredAt", data.getExpiredAt()));
        });
        return CommandResultType.SUCCESS;
    }
}
