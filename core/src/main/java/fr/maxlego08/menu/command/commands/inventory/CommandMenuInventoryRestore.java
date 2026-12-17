package fr.maxlego08.menu.command.commands.inventory;

import fr.maxlego08.menu.api.text.Placeholders;

import com.mojang.brigadier.arguments.StringArgumentType;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.players.inventory.ZClearedInventoryService;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * {@code /zm inventory restore <player> <aside|quarantine|pending>}: gives back to an online player what zMenu kept for
 * them. {@code aside} gives back records kept aside as suspected duplicates or that could not be read before, and asks
 * for a second run within 30 seconds; {@code quarantine} reads the unreadable items again; {@code pending} gives the
 * items that had no room.
 */
public class CommandMenuInventoryRestore extends SubCommand<ZMenuPlugin> {

    private static final long CONFIRM_MILLIS = 30_000;
    private static final String[] KINDS = {"aside", "quarantine", "pending"};

    private final Map<String, Long> confirmations = new ConcurrentHashMap<>();

    public CommandMenuInventoryRestore(ZMenuPlugin plugin) {
        super(plugin, "restore");
        this.setPermission(Permission.ZMENU_INVENTORY_RESTORE.getPermission());
        this.addRequiredArgument(Commands.argument("player", ArgumentTypes.player()));
        this.addRequiredArgument(Commands.argument("what", StringArgumentType.word()).suggests((ctx, builder) -> {
            for (String kind : KINDS) {
                if (kind.startsWith(builder.getRemainingLowerCase())) builder.suggest(kind);
            }
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        Player target = commandDispatch.resolvePlayer("player").orElse(null);
        if (target == null) {
            MessageUtils.message(sender, Message.COMMAND_PLAYER_NOT_ONLINE);
            return CommandResultType.FAILURE;
        }
        String what = commandDispatch.getArgument("what", String.class).toLowerCase(Locale.ROOT);

        ZClearedInventoryService service = (ZClearedInventoryService) this.plugin.getClearedInventoryService();
        Function<Player, ZClearedInventoryService.Restored> restore;
        switch (what) {
            case "aside" -> {
                String confirmationKey = sender.getName() + ":" + target.getUniqueId();
                Long askedAt = this.confirmations.remove(confirmationKey);
                if (askedAt == null || System.currentTimeMillis() - askedAt > CONFIRM_MILLIS) {
                    this.confirmations.put(confirmationKey, System.currentTimeMillis());
                    MessageUtils.message(sender, Message.INVENTORY_RESTORE_CONFIRM, Placeholders.raw("player", target.getName()));
                    return CommandResultType.SUCCESS;
                }
                restore = service::restoreSetAside;
            }
            case "quarantine" -> restore = service::restoreQuarantine;
            case "pending" -> restore = service::claim;
            default -> {
                MessageUtils.message(sender, Message.INVENTORY_RESTORE_UNKNOWN, Placeholders.raw("what", what));
                return CommandResultType.SUCCESS;
            }
        }
        this.plugin.getScheduler().runAtEntity(target, task -> {
            ZClearedInventoryService.Restored restored = restore.apply(target);
            MessageUtils.message(sender, Message.INVENTORY_RESTORE_DONE, new Placeholders().withNumber("given", restored.given()).withRaw("player", target.getName()).withNumber("pending", restored.pending()).withNumber("unreadable", restored.unreadable()));
        });
        return CommandResultType.SUCCESS;
    }
}
