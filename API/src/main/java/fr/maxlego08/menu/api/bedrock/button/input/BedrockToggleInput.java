package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.ToggleComponent;
import org.jetbrains.annotations.NotNull;

public class BedrockToggleInput extends VanillaBedrockInput {
    private final TextTemplate defaultValueTemplate;

    public BedrockToggleInput(@NotNull String text, @NotNull String defaultValue) {
        super(BedrockComponentType.TOGGLE, text);
        this.defaultValueTemplate = TextService.get().flow().compileText(defaultValue);
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        boolean defaultValue = Boolean.parseBoolean(this.defaultValueTemplate.render(placeholders.values(), player));
        return ToggleComponent.of(this.legacyText(context), defaultValue);
    }
}