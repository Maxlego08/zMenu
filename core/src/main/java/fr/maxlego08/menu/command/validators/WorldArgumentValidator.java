package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
public class WorldArgumentValidator implements MessageArgumentValidator {

    private final Plugin plugin;

    public WorldArgumentValidator(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean isValid(String value) {
        return this.plugin.getServer().getWorld(value) != null;
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_WORLD;
    }

    @Override
    public String getType() {
        return "world";
    }
}
