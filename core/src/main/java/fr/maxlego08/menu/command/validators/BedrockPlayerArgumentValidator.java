package fr.maxlego08.menu.command.validators;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.command.CommandArgumentValidator;
import fr.maxlego08.menu.api.utils.Message;

@AutoCommandArgumentValidator
@RequireSupport(RequireSupport.SupportType.BEDROCK_INVENTORY)
public class BedrockPlayerArgumentValidator implements CommandArgumentValidator {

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
    public Message getErrorMessage() {
        return Message.COMMAND_ARGUMENT_ONLINE_PLAYER;
    }

    @Override
    public String getType() {
        return "bedrock-player";
    }
}
