package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.LabelComponent;
import org.jetbrains.annotations.NotNull;

public class BedrockLabel extends VanillaBedrockInput {

    public BedrockLabel(@NotNull String text) {
        super(BedrockComponentType.LABEL, text);
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        return LabelComponent.of(this.legacyText(context));
    }
}