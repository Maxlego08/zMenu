package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
public class BooleanArgumentValidator implements MessageArgumentValidator {
    @Override
    public boolean isValid(String value) {
        return value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false");
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_BOOLEAN;
    }

    @Override
    public String getType() {
        return "boolean";
    }
}