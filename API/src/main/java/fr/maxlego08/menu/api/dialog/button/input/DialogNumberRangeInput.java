package fr.maxlego08.menu.api.dialog.button.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import fr.robie.minimessageflow.Values;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

public class DialogNumberRangeInput extends VanillaDialogInput {

    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");
    private final ResolvableInt width;
    private final TextTemplate labelFormat;
    private final ResolvableFloat start;
    private final ResolvableFloat end;
    private final ResolvableFloat step;

    private final @Nullable ResolvableFloat initialValue;
    private final Supplier<Float> initialValueSupplier;

    public DialogNumberRangeInput(
            @NotNull String label,
            int width,
            @NotNull String labelFormat,
            float start,
            float end,
            float step,
            @NotNull String initialValue
    ) {
        this(label, ResolvableInt.of(width), labelFormat, ResolvableFloat.of(start), ResolvableFloat.of(end), ResolvableFloat.of(step), ResolvableFloat.auto(initialValue));
    }

    public DialogNumberRangeInput(
            @NotNull String label,
            @NotNull ResolvableInt width,
            @NotNull String labelFormat,
            @NotNull ResolvableFloat start,
            @NotNull ResolvableFloat end,
            @NotNull ResolvableFloat step,
            @Nullable ResolvableFloat initialValue
    ) {
        super(DialogInputType.NUMBER_RANGE, label);
        this.width = width;
        this.labelFormat = TextService.get().flow().compileText(labelFormat);
        this.start = start;
        this.end = end;
        this.step = step;
        this.initialValue = initialValue;
        this.initialValueSupplier = null;
    }

    public Optional<Supplier<Float>> getInitialValueSupplierX() {
        return Optional.ofNullable(this.initialValueSupplier);
    }

    @Override
    public DialogInput build(@NotNull DialogRenderContext<DialogInput, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        Values values = placeholders.values();

        Component label = this.getLabel().render(values, player);
        String labelFormat = this.labelFormat.render(values, player);

        int width = Math.clamp(Resolvable.resolveOrDefault(context, this.width, 200), 1, 1024);
        float start = Resolvable.resolveOrDefault(context, this.start, 0f);
        float end = Resolvable.resolveOrDefault(context, this.end, 100f);
        float step = Resolvable.resolveOrDefault(context, this.step, 1f);

        Optional<Supplier<Float>> initialValueSupplierX = this.getInitialValueSupplierX();
        float initialValue = initialValueSupplierX.map(Supplier::get).orElseGet(() -> Resolvable.resolveOrDefault(context, this.initialValue, (start + end) / 2));

        if (initialValue > end || initialValue < start) {
            if (Configuration.enableDebug) {
                LOGGER.info("The initial value of the number range input is out of bounds. Start: {}, End: {}, Initial Value: {}. Setting to middle value.", start, end, initialValue);
            }
            initialValue = (start + end) / 2;
        }
        return DialogInput.numberRange(this.key, width, label, labelFormat, start, end, initialValue, step);
    }
}