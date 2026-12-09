package fr.maxlego08.menu.api.menu.option;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Enum for methods of temporarily granting operator permissions to a player for running privileged actions.
 */
public enum OpGrantMethod {
    /**
     * Grants permissions by Bukkit Attachment, running the action as an attached op.
     */
    ATTACHMENT {
        @Override
        public void execute(@NotNull Player player, @NotNull Plugin plugin, @NotNull Runnable action) {
            var attachment = player.addAttachment(plugin);
            try {
                attachment.setPermission("*", true);
                action.run();
            } finally {
                player.removeAttachment(attachment);
            }
        }
    },
    /**
     * Grants permission by setting the player as op, running the action, then restoring the status.
     */
    SET_OP {
        @Override
        public void execute(@NotNull Player player, @NotNull Plugin plugin, @NotNull Runnable action) {
            boolean wasOp = player.isOp();
            try {
                player.setOp(true);
                action.run();
            } finally {
                player.setOp(wasOp);
            }
        }
    },
    /**
     * Combines ATTACHMENT and SET_OP for maximum compatibility/range.
     */
    BOTH {
        @Override
        public void execute(@NotNull Player player, @NotNull Plugin plugin, @NotNull Runnable action) {
            boolean wasOp = player.isOp();
            var attachment = player.addAttachment(plugin);
            try {
                player.setOp(true);
                attachment.setPermission("*", true);
                action.run();
            } finally {
                player.removeAttachment(attachment);
                player.setOp(wasOp);
            }
        }
    }
    ;

    /**
     * Runs an action with operator permissions, then takes them back, even when the action throws.
     *
     * @param player the player who gets the permissions
     * @param plugin the plugin that owns the permission attachment
     * @param action the action to run
     */
    public abstract void execute(@NotNull Player player,@NotNull Plugin plugin,@NotNull Runnable action);
}
