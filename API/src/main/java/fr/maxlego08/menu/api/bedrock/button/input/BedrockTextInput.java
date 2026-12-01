package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.InputComponent;
import org.jetbrains.annotations.NotNull;

public class BedrockTextInput extends VanillaBedrockInput {
    private final TextTemplate defaultTextTemplate;

    public BedrockTextInput(@NotNull String text, @NotNull String defaultText) {
        super(BedrockComponentType.INPUT, text);
        this.defaultTextTemplate = TextService.get().flow().compileText(defaultText);
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();
        return InputComponent.of(this.legacyText(context), TextService.render(this.defaultTextTemplate, placeholders, player));
    }
}
