package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
public class IntArgumentValidator implements MessageArgumentValidator {
    @Override
    public boolean isValid(String value) {
        try {
            Integer.parseInt(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_INTEGER;
    }

    @Override
    public String getType() {
        return "integer";
    }
}
