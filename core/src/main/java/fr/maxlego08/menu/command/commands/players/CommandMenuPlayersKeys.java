package fr.maxlego08.menu.command.commands.players;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.players.Data;
import fr.maxlego08.menu.players.DataManager;
import fr.maxlego08.menu.players.PlayerData;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.robie.paperdispatch.argument.OfflinePlayerArgument;
import fr.robie.paperdispatch.cache.OfflinePlayerCache;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class CommandMenuPlayersKeys extends SubCommand<ZMenuPlugin> {

    public CommandMenuPlayersKeys(ZMenuPlugin plugin) {
        super(plugin, "keys");
        this.setPermission(Permission.ZMENU_PLAYERS_KEYS.getPermission());
        this.addRequiredArgument("player", new OfflinePlayerArgument());
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        DataManager dataManager = commandDispatch.getPlugin().getDataManager();

        UUID targetId = commandDispatch.getArgument("player", UUID.class);
        PlayerDataCommands.whenLoaded(commandDispatch.getPlugin(), commandDispatch.getSender(), targetId, () -> {
            Optional<PlayerData> optional = dataManager.getPlayer(targetId);
            Collection<Data> collection = optional.map(PlayerData::getDatas).orElse(List.of());

            if (collection.isEmpty()) {
                MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_KEYS_EMPTY, Placeholders.raw("player", OfflinePlayerCache.getGlobalInstance().getName(targetId)));
                return;
            }

            List<String> keyList = new ArrayList<>(collection.size());
            for (Data data : collection) {
                keyList.add(data.getKey());
            }
            String keys = ZUtils.toList(keyList, "§8", "§7");
            MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_KEYS_SUCCESS, Placeholders.raw("keys", keys).withRaw("player", OfflinePlayerCache.getGlobalInstance().getName(targetId)));
        });
        return CommandResultType.SUCCESS;
    }
}
