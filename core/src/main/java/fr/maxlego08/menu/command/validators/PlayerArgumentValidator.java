package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
public class PlayerArgumentValidator implements MessageArgumentValidator {

    private final Plugin plugin;

    public PlayerArgumentValidator(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean isValid(String value) {
        if (value.equalsIgnoreCase("%player%")) return true;
        return this.plugin.getServer().getOfflinePlayer(value).hasPlayedBefore();
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_PLAYER;
    }

    @Override
    public String getType() {
        return "player";
    }
}
