package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.bedrock.BedrockComponentType;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.bedrock.option.BedrockSimpleOption;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.component.Component;
import org.geysermc.cumulus.component.DropdownComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A drop-down component of a custom Bedrock form.
 */
public class BedrockDropDownInput extends VanillaBedrockInput {
    private final List<BedrockSimpleOption> options;

    /**
     * Creates a drop-down. The last option marked as initial value is selected first, the first option when none is.
     *
     * @param text    the label, compiled once by the text engine
     * @param options the options, in order
     */
    public BedrockDropDownInput(@NotNull String text, @NotNull List<@NotNull BedrockSimpleOption> options) {
        super(BedrockComponentType.DROP_DOWN, text);
        this.options = options;
    }

    @Override
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        List<String> options = new ArrayList<>(this.options.size());
        int defaultOption = 0;
        for (int i = 0; i < this.options.size(); i++) {
            BedrockSimpleOption option = this.options.get(i);
            options.add(TextService.legacy(option.optionNameTemplate(), placeholders, player));
            if (option.initialValue()) {
                defaultOption = i;
            }
        }
        return DropdownComponent.of(this.legacyText(context), options, defaultOption);
    }

    @Override
    public @Nullable List<String> choiceIds() {
        if (this.options.stream().allMatch(option -> option.id() == null)) return null;
        List<String> ids = new ArrayList<>(this.options.size());
        for (int i = 0; i < this.options.size(); i++) {
            String id = this.options.get(i).id();
            ids.add(id == null ? String.valueOf(i) : id);
        }
        return ids;
    }
}
