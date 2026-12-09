package fr.maxlego08.menu.api.bedrock.button.component;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.button.Button;
import org.geysermc.cumulus.component.ButtonComponent;
import org.jetbrains.annotations.Nullable;

/**
 * A button of a simple Bedrock form.
 */
public abstract class BedrockComponentButton extends Button {

    /**
     * Called when the form is rendered, before {@link #build}. Does nothing by default.
     *
     * @param context the render context
     */
    public void onRender(BedrockRenderContext<ButtonComponent> context) {
    }

    /**
     * Builds the button of the form.
     *
     * @param context the render context
     * @return the button, or null to leave it out
     */
    @Nullable
    public ButtonComponent build(BedrockRenderContext<ButtonComponent> context) {
        return null;
    }
}