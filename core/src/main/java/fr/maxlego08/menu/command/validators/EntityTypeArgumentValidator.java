package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

@AutoCommandArgumentValidator
public class EntityTypeArgumentValidator implements MessageArgumentValidator {

    @Override
    public boolean isValid(String value) {
        try {
            EntityType.valueOf(value.toUpperCase(Locale.ROOT));
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_ENTITY;
    }

    @Override
    public String getType() {
        return "entity-type";
    }
}
