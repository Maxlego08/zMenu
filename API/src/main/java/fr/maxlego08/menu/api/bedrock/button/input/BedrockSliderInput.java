package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.SliderComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class BedrockSliderInput extends VanillaBedrockInput {
    private final ResolvableFloat start;
    private final ResolvableFloat end;
    private final ResolvableFloat step;
    private final @Nullable ResolvableFloat initialValue;

    public BedrockSliderInput(@NotNull String text, float start, float end, float step, @NotNull String initialValue) {
        this(text, ResolvableFloat.of(start), ResolvableFloat.of(end), ResolvableFloat.of(step), ResolvableFloat.auto(initialValue));
    }

    public BedrockSliderInput(@NotNull String text, @NotNull ResolvableFloat start, @NotNull ResolvableFloat end, @NotNull ResolvableFloat step, @Nullable ResolvableFloat initialValue) {
        super(BedrockComponentType.SLIDER, text);
        this.start = Objects.requireNonNull(start, "start cannot be null");
        this.end = Objects.requireNonNull(end, "end cannot be null");
        this.step = Objects.requireNonNull(step, "step cannot be null");
        this.initialValue = initialValue;
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        MenuPlugin menuPlugin = context.getPlugin();

        float start = Resolvable.resolveOrDefault(context, this.start, 0f);
        float end = Resolvable.resolveOrDefault(context, this.end, 100f);
        float step = Resolvable.resolveOrDefault(context, this.step, 1f);
        float middle = (start + end) / 2;
        float initialValueFloat = Resolvable.resolveOrDefault(context, this.initialValue, middle);
        if (initialValueFloat > end || initialValueFloat < start) {
            if (Configuration.enableDebug) {
                menuPlugin.getLogger().info("The initial value of the slider input is out of bounds. Start: " + start + ", End: " + end + ", Initial Value: " + initialValueFloat + ". Setting to middle value.");
            }
            initialValueFloat = middle;
        }
        return SliderComponent.of(this.legacyText(context), start, end, step, initialValueFloat);
    }
}
