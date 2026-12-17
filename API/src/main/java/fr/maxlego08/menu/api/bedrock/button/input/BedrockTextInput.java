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

/**
 * A text field of a custom Bedrock form.
 */
public class BedrockTextInput extends VanillaBedrockInput {
    private final TextTemplate placeholderTemplate;
    private final TextTemplate defaultTextTemplate;

    /**
     * Creates a text field with a hint.
     *
     * @param text       The label above the box.
     * @param placeholder The grey hint shown while the box is empty.
     * @param defaultText The text the box starts with.
     */
    public BedrockTextInput(@NotNull String text, @NotNull String placeholder, @NotNull String defaultText) {
        super(BedrockComponentType.INPUT, text);
        this.placeholderTemplate = TextService.get().flow().compileText(placeholder);
        this.defaultTextTemplate = TextService.get().flow().compileText(defaultText);
    }

    /**
     * Creates a text field without hint.
     *
     * @param text        The label above the box.
     * @param defaultText The text the box starts with.
     */
    public BedrockTextInput(@NotNull String text, @NotNull String defaultText) {
        this(text, "", defaultText);
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();
        return InputComponent.of(this.legacyText(context), TextService.render(this.placeholderTemplate, placeholders, player),
                TextService.render(this.defaultTextTemplate, placeholders, player));
    }
}
