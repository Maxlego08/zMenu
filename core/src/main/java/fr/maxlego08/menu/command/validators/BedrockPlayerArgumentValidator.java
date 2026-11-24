package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.common.utils.Message;
import org.jetbrains.annotations.NotNull;

@AutoCommandArgumentValidator
@RequireSupport(RequireSupport.SupportType.BEDROCK_INVENTORY)
public class BedrockPlayerArgumentValidator implements MessageArgumentValidator {

    private final BedrockService bedrockManager;
    private final Boolean geyserSupport;

    public BedrockPlayerArgumentValidator(MenuPlugin plugin) {
        this.bedrockManager = plugin.getBedrockManager();
        this.geyserSupport = this.bedrockManager != null;
    }

    @Override
    public boolean isValid(String value) {
        return this.geyserSupport && this.bedrockManager.isBedrockPlayer(value);
    }

    @Override
    public @NotNull Message getMessage() {
        return Message.COMMAND_ARGUMENT_ONLINE_PLAYER;
    }

    @Override
    public String getType() {
        return "bedrock-player";
    }
}
