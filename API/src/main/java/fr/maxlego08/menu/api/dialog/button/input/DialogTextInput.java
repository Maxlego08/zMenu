package fr.maxlego08.menu.api.dialog.button.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import fr.robie.minimessageflow.Values;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.function.Supplier;

public class DialogTextInput extends VanillaDialogInput {

    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");
    private final int width;
    private final boolean labelVisible;
    private final Supplier<String> defaultTextSupplier;
    private final String defaultText;
    /**
     * {@link #defaultText} compiled once, read as text: the input shows it as written.
     */
    private final TextTemplate defaultTextTemplate;
    private final Integer maxLength;
    private final Integer multilineMaxLines;
    private final Integer multilineHeight; // Value between 1 and 512 — Height of input.

    public DialogTextInput(
            String label,
            Boolean textVisible,
            String defaultValue,
            int width,
            Integer maxLength,
            Integer multilineMaxLines,
            Integer multilineHeight
    ) {
        super(DialogInputType.TEXT, label);
        this.width = Math.clamp(width, 1, 1024);
        this.labelVisible = textVisible;
        this.defaultTextSupplier = null;
        this.defaultText = defaultValue;
        this.defaultTextTemplate = TextService.get().flow().compileText(defaultValue == null ? "" : defaultValue);
        this.maxLength = maxLength;
        this.multilineMaxLines = multilineMaxLines != null ? Math.max(multilineMaxLines, 1) : null;
        this.multilineHeight = multilineHeight != null ? Math.clamp(multilineHeight, 1, 512) : null;
    }

    public Optional<Supplier<String>> getDefaultTextSupplierX() {
        return Optional.ofNullable(this.defaultTextSupplier);
    }

    @Override
    public DialogInput build(@NotNull DialogRenderContext<DialogInput, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();
        Values values = placeholders.values();

        Optional<Supplier<String>> defaultTextSupplierX = this.getDefaultTextSupplierX();
        String defaultText = defaultTextSupplierX.isPresent()
                ? TextService.get().flow().formatText(defaultTextSupplierX.get().get(), values, player)
                : this.defaultTextTemplate.render(values, player);

        int maxLength = this.maxLength != null ? this.maxLength : defaultText.length();
        int multilineMaxLines = this.multilineMaxLines;
        int multilineHeight = this.multilineHeight;

        TextDialogInput.MultilineOptions multilineOptions = null;
        if (multilineMaxLines > 0 && multilineHeight > 0) {
            multilineOptions = TextDialogInput.MultilineOptions.create(multilineMaxLines, multilineHeight);
        }

        if (defaultText.length() > maxLength) {
            if (Configuration.enableInformationMessage) {
                LOGGER.warn("The default text of the text input is longer than the maximum length. Truncating to fit the maximum length.");
            }
            defaultText = defaultText.substring(0, maxLength);
        }
        return DialogInput.text(this.key, this.width, this.getLabelTemplate().render(values, player), this.labelVisible, defaultText, maxLength, multilineOptions);
    }
}
