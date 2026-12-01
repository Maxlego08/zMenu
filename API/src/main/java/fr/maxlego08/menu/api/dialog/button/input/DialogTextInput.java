package fr.maxlego08.menu.api.dialog.button.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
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
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

public class DialogTextInput extends VanillaDialogInput {

    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");
    private final ResolvableInt width;
    private final ResolvableBoolean labelVisible;
    private final Supplier<String> defaultTextSupplier;
    private final TextTemplate defaultText;
    private final @Nullable ResolvableInt maxLength;
    private final @Nullable ResolvableInt multilineMaxLines;
    private final @Nullable ResolvableInt multilineHeight;

    public DialogTextInput(
            String label,
            Boolean textVisible,
            String defaultValue,
            int width,
            Integer maxLength,
            Integer multilineMaxLines,
            Integer multilineHeight
    ) {
        this(label, ResolvableBoolean.of(textVisible == null || textVisible), defaultValue, ResolvableInt.of(width),
                maxLength != null ? ResolvableInt.of(maxLength) : null,
                multilineMaxLines != null ? ResolvableInt.of(multilineMaxLines) : null,
                multilineHeight != null ? ResolvableInt.of(multilineHeight) : null);
    }

    public DialogTextInput(
            String label,
            @NotNull ResolvableBoolean textVisible,
            String defaultValue,
            @NotNull ResolvableInt width,
            @Nullable ResolvableInt maxLength,
            @Nullable ResolvableInt multilineMaxLines,
            @Nullable ResolvableInt multilineHeight
    ) {
        super(DialogInputType.TEXT, label);
        this.width = width;
        this.labelVisible = textVisible;
        this.defaultTextSupplier = null;
        this.defaultText = TextService.get().flow().compileText(defaultValue == null ? "" : defaultValue);
        this.maxLength = maxLength;
        this.multilineMaxLines = multilineMaxLines;
        this.multilineHeight = multilineHeight;
    }

    public Optional<Supplier<String>> getDefaultTextSupplierX() {
        return Optional.ofNullable(this.defaultTextSupplier);
    }

    public TextTemplate getDefaultText() {
        return this.defaultText;
    }

    @Override
    public DialogInput build(@NotNull DialogRenderContext<DialogInput, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();
        Values values = placeholders.values();

        Optional<Supplier<String>> defaultTextSupplierX = this.getDefaultTextSupplierX();
        String defaultText = defaultTextSupplierX.isPresent()
                ? TextService.get().flow().formatText(defaultTextSupplierX.get().get(), values, player)
                : this.defaultText.render(values, player);

        int width = Math.clamp(Resolvable.resolveOrDefault(context, this.width, 200), 1, 1024);
        boolean labelVisible = Resolvable.resolveOrDefault(context, this.labelVisible, true);
        int maxLength = Resolvable.resolveOrDefault(context, this.maxLength, defaultText.length());
        int multilineMaxLines = Math.max(Resolvable.resolveOrDefault(context, this.multilineMaxLines, 1), 1);
        int multilineHeight = Math.clamp(Resolvable.resolveOrDefault(context, this.multilineHeight, 20), 1, 512);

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
        return DialogInput.text(this.key, width, this.getLabel().render(values, player), labelVisible, defaultText, maxLength, multilineOptions);
    }
}
