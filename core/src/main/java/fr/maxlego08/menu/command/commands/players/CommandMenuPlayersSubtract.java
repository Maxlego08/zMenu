package fr.maxlego08.menu.command.commands.players;

import fr.maxlego08.menu.api.text.Placeholders;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.argument.OfflinePlayerArgument;
import fr.robie.paperdispatch.cache.OfflinePlayerCache;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public class CommandMenuPlayersSubtract extends SubCommand<ZMenuPlugin> {

    public CommandMenuPlayersSubtract(ZMenuPlugin plugin) {
        super(plugin, "subtract", "sub");
        this.setPermission(Permission.ZMENU_PLAYERS_SUBTRACT.getPermission());
        this.addRequiredArgument("player", new OfflinePlayerArgument());
        this.addRequiredArgument(Commands.argument("key", new NonSpaceStringArgumentType()).suggests((ctx, builder) -> {
            UUID targetId = ctx.getArgument("player", UUID.class);
            this.plugin.getDataManager().getKeys(targetId).stream().filter(entry -> entry.toLowerCase().startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        }));
        this.addRequiredArgument(Commands.argument("number", IntegerArgumentType.integer()).suggests((ctx, builder) -> {
            for (int i = 1; i <= 10; i++) {
                if (String.valueOf(i).startsWith(builder.getRemainingLowerCase())) {
                    builder.suggest(String.valueOf(i));
                }
            }
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        UUID targetId = commandDispatch.getArgument("player", UUID.class);
        String key = commandDispatch.getArgument("key", String.class);
        int value = commandDispatch.getArgument("number", Integer.class);

        commandDispatch.getPlugin().getVariableService().increment(VariableRef.player(targetId, key), BigDecimal.valueOf(-value), null);
        MessageUtils.message(commandDispatch.getSender(), Message.PLAYERS_DATA_SUBTRACT, Placeholders.raw("player", OfflinePlayerCache.getGlobalInstance().getName(targetId)).withRaw("key", key));

        return CommandResultType.SUCCESS;
    }
}
