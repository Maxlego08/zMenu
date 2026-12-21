package fr.maxlego08.menu.command.commands.storage;

import fr.maxlego08.menu.api.text.Placeholders;

import com.mojang.brigadier.arguments.StringArgumentType;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.storage.StorageMigration;
import fr.maxlego08.menu.storage.ZStorageManager;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code /zm storage migrate <target>}: copies every zMenu data of the storage in use to another
 * one. It asks for a second run within 30 seconds, then copies in the background.
 */
public class CommandMenuStorageMigrate extends SubCommand<ZMenuPlugin> {

    private static final long CONFIRM_MILLIS = 30_000;
    private static final String[] TARGETS = {"SQLITE", "MYSQL", "MARIADB", "POSTGRESQL", "REDIS", "MONGODB"};

    private final Map<String, Long> confirmations = new ConcurrentHashMap<>();

    public CommandMenuStorageMigrate(ZMenuPlugin plugin) {
        super(plugin, "migrate");
        this.setPermission(Permission.ZMENU_STORAGE_MIGRATE.getPermission());
        this.addRequiredArgument(Commands.argument("target", StringArgumentType.word()).suggests((ctx, builder) -> {
            for (String target : TARGETS) {
                if (target.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase())) builder.suggest(target);
            }
            return builder.buildFuture();
        }));
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        CommandSender sender = commandDispatch.getSender();
        String target = commandDispatch.getArgument("target", String.class).toUpperCase(Locale.ROOT);
        String confirmationKey = sender.getName() + ":" + target;

        Long askedAt = this.confirmations.remove(confirmationKey);
        if (askedAt == null || System.currentTimeMillis() - askedAt > CONFIRM_MILLIS) {
            this.confirmations.put(confirmationKey, System.currentTimeMillis());
            MessageUtils.message(sender, Message.STORAGE_MIGRATE_CONFIRM, Placeholders.raw("target", target));
            return CommandResultType.SUCCESS;
        }

        MessageUtils.message(sender, Message.STORAGE_MIGRATE_START, Placeholders.raw("target", target));
        this.plugin.getScheduler().runAsync(task -> {
            try {
                StorageMigration.Result result = ((ZStorageManager) this.plugin.getStorageManager()).migrateTo(target,
                        step -> this.reply(sender, Message.STORAGE_MIGRATE_PROGRESS, Placeholders.raw("step", step)));
                this.reply(sender, Message.STORAGE_MIGRATE_DONE, Placeholders.raw("target", String.valueOf(target)).withNumber("variables", result.variables()).withNumber("inventories", result.inventories()).withNumber("worlds", result.worlds()).withNumber("animations", result.animations()));
            } catch (Exception exception) {
                Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
                Throwable root = rootCause(exception);
                if (hasDatabaseError(exception)) {
                    Logger.error("Unable to copy the zMenu data to " + target + ": " + root.getClass().getSimpleName() + ": " + root.getMessage());
                } else {
                    Logger.error("Unable to copy the zMenu data to " + target, exception);
                }
                this.reply(sender, Message.STORAGE_MIGRATE_ERROR, Placeholders.raw("target", String.valueOf(target)).withRaw("error", String.valueOf(cause.getMessage())));
            }
        });
        return CommandResultType.SUCCESS;
    }

    /**
     * Whether a database driver error caused the failure. The connection pool already logs it with
     * its stack trace, so only the message of its deepest cause is logged again.
     */
    private static boolean hasDatabaseError(Throwable throwable) {
        for (Throwable cause = throwable; cause != null; cause = cause.getCause() == cause ? null : cause.getCause()) {
            if (cause instanceof SQLException) return true;
        }
        return false;
    }

    private static Throwable rootCause(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        return root;
    }

    private void reply(CommandSender sender, Message message, Placeholders values) {
        this.plugin.getScheduler().runNextTick(task -> MessageUtils.message(sender, message, values));
    }
}
