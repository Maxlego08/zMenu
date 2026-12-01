package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.ToggleComponent;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class BedrockToggleInput extends VanillaBedrockInput {
    private final ResolvableBoolean defaultValue;

    public BedrockToggleInput(@NotNull String text, @NotNull String defaultValue) {
        this(text, ResolvableBoolean.auto(defaultValue));
    }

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
