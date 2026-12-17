package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import org.jetbrains.annotations.NotNull;

/**
 * A built-in component of a custom Bedrock form, with a label.
 */
public abstract class VanillaBedrockInput extends BedrockInputButton {
    private final BedrockComponentType type;
    private final transient Template textTemplate;

    /**
     * Creates a component.
     *
     * @param type the kind of component
     * @param text the label, compiled once by the text engine
     */
    protected VanillaBedrockInput(@NotNull BedrockComponentType type, @NotNull String text) {
        this.type = type;
        this.textTemplate = TextService.get().flow().compile(text);
    }

    /**
     * Returns the label template.
     *
     * @return the label, compiled once
     */
    public @NotNull Template getTextTemplate() {
        return this.textTemplate;
    }

    /**
     * The text rendered for the form's player with its values, as legacy text.
     *
     * @param context the render context
     * @return the rendered label
     */
    protected @NotNull String legacyText(@NotNull BedrockRenderContext<?> context) {
        return TextService.legacy(this.textTemplate, context.getPlaceholders(), context.getPlayer());
    }

    /**
     * Returns the kind of component.
     *
     * @return the component type
     */
    public @NotNull BedrockComponentType getType() {
        return this.type;
    }
}
