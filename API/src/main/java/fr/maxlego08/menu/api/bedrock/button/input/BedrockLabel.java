package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.LabelComponent;
import org.jetbrains.annotations.NotNull;

/**
 * A line of text in a custom Bedrock form.
 */
public class BedrockLabel extends VanillaBedrockInput {

    /**
     * Creates a label.
     *
     * @param text the text, compiled once by the text engine
     */
    public BedrockLabel(@NotNull String text) {
        super(BedrockComponentType.LABEL, text);
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        return LabelComponent.of(this.legacyText(context));
    }
}