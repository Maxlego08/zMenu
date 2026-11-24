package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
public class DoubleArgumentValidator implements MessageArgumentValidator {
    @Override
    public boolean isValid(String value) {
        try {
            Double.parseDouble(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_DOUBLE;
    }

    @Override
    public String getType() {
        return "double";
    }
}