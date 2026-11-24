package fr.maxlego08.menu.api.bedrock.button.component;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.button.Button;
import org.geysermc.cumulus.component.ButtonComponent;
import org.jetbrains.annotations.Nullable;

public abstract class BedrockComponentButton extends Button {

    public void onRender(BedrockRenderContext<ButtonComponent> context) {
    }

    @Nullable
    public ButtonComponent build(BedrockRenderContext<ButtonComponent> context) {
        return null;
    }
}