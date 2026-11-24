package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
public class OnlinePlayerArgumentValidator implements MessageArgumentValidator {

    private final Plugin plugin;

    public OnlinePlayerArgumentValidator(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean isValid(String value) {
        if (value.equalsIgnoreCase("%player%")) return true;
        return this.plugin.getServer().getPlayerExact(value) != null;
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_ONLINE_PLAYER;
    }

    @Override
    public String getType() {
        return "online-player";
    }
}
