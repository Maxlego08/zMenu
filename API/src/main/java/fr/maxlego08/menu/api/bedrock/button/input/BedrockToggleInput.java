package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.ToggleComponent;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * An on/off switch of a custom Bedrock form.
 */
public class BedrockToggleInput extends VanillaBedrockInput {
    private final ResolvableBoolean defaultValue;

    /**
     * Creates a toggle.
     *
     * @param text         the label, compiled once by the text engine
     * @param defaultValue the initial state, a boolean or a placeholder expression
     */
    public BedrockToggleInput(@NotNull String text, @NotNull String defaultValue) {
        this(text, ResolvableBoolean.auto(defaultValue));
    }

    /**
     * Creates a toggle.
     *
     * @param text         the label, compiled once by the text engine
     * @param defaultValue the initial state, off when it cannot be resolved
     */
    public BedrockToggleInput(@NotNull String text, @NotNull ResolvableBoolean defaultValue) {
        super(BedrockComponentType.TOGGLE, text);
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue cannot be null");
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        boolean defaultValue = Resolvable.resolveOrDefault(context, this.defaultValue, false);
        return ToggleComponent.of(this.legacyText(context), defaultValue);
    }
}
