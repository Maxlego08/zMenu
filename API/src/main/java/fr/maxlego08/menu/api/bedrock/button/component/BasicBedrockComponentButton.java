package fr.maxlego08.menu.api.bedrock.button.component;

import fr.maxlego08.menu.api.bedrock.BedrockImageType;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.component.ButtonComponent;
import org.geysermc.cumulus.util.FormImage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class BasicBedrockComponentButton extends BedrockComponentButton {
    private final Template textTemplate;
    private final ResolvableEnum<BedrockImageType> resolvableImageType;
    private final TextTemplate imageDataTemplate;

    public BasicBedrockComponentButton(@NotNull String text) {
        this(text, BedrockImageType.NONE, null);
    }

    public BasicBedrockComponentButton(@NotNull String text, @NotNull BedrockImageType imageType, @Nullable String imageData) {
        this(TextService.get().flow().compile(text), ResolvableEnum.of(BedrockImageType.class, imageType), imageData != null ? TextService.get().flow().compileText(imageData) : null);
    }

    public BasicBedrockComponentButton(@NotNull Template textTemplate, @NotNull ResolvableEnum<BedrockImageType> resolvableImageType, @Nullable TextTemplate imageDataTemplate) {
        Objects.requireNonNull(textTemplate, "textTemplate cannot be null");
        Objects.requireNonNull(resolvableImageType, "resolvableImageType cannot be null");
        this.textTemplate = textTemplate;
        this.resolvableImageType = resolvableImageType;
        this.imageDataTemplate = imageDataTemplate;
    }

    /**
     * @return the button's text, compiled once
     */
    public @NotNull Template getTextTemplate() {
        return this.textTemplate;
    }

    public @NotNull String getText() {
        return this.textTemplate.source();
    }

    @Override
    public ButtonComponent build(BedrockRenderContext<ButtonComponent> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        String parsedText = TextService.legacy(this.textTemplate, placeholders, player);
        BedrockImageType imageType = Resolvable.resolveOrDefault(context, this.resolvableImageType, BedrockImageType.NONE);
        if (Configuration.enableDebug && this.resolvableImageType.isDynamic() && this.resolvableImageType.resolve(context) == null) {
            context.getPlugin().getLogger().info("The image type '" + this.resolvableImageType.getExpression() + "' of a bedrock button is not valid. Using NONE.");
        }
        if (imageType != BedrockImageType.NONE && this.imageDataTemplate != null) {
            String parsedImageData = this.imageDataTemplate.render(placeholders.values(), player);
            return ButtonComponent.of(parsedText, FormImage.Type.valueOf(imageType.name()), parsedImageData);
        }
        return ButtonComponent.of(parsedText);
    }
}
