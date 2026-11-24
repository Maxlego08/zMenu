package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.command.CommandArgumentValidator;
import fr.maxlego08.menu.common.utils.Message;
import org.jetbrains.annotations.NotNull;

/**
 * A zMenu validator whose error is one of zMenu's configurable {@link Message}s, sent with its message type.
 */
public interface MessageArgumentValidator extends CommandArgumentValidator {

    @NotNull
    Message getMessage();

    @Override
    default @NotNull String getErrorMessage() {
        return this.getMessage().getMessage();
    }
}
