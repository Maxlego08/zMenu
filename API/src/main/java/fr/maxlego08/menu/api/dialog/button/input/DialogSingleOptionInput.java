package fr.maxlego08.menu.api.dialog.button.input;

import com.google.common.base.Preconditions;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogInputType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.dialog.option.SingleOption;
import fr.robie.minimessageflow.Values;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * An input cycling through a list of options; the id of the chosen option is sent back.
 */
public class DialogSingleOptionInput extends VanillaDialogInput {
    private final ResolvableInt width;
    private final ResolvableBoolean labelVisible;
    private final List<SingleOption> singleOptions;

    /**
     * Creates an option input with fixed values.
     *
     * @param label         the label, a MiniMessage text
     * @param width         the width, in pixels
     * @param labelVisible  whether the label is shown
     * @param singleOptions the options, in order
     */
    public DialogSingleOptionInput(@NotNull String label, int width, boolean labelVisible, @NotNull List<@NotNull SingleOption> singleOptions) {
        this(label, ResolvableInt.of(width), ResolvableBoolean.of(labelVisible), singleOptions);
    }

    /**
     * Creates an option input whose values may be placeholders, resolved each time the dialog opens; a width that
     * cannot be resolved is 200 (clamped to 1-1024), a visibility that cannot be resolved is true.
     *
     * @param label         the label, a MiniMessage text
     * @param width         the width, in pixels
     * @param labelVisible  whether the label is shown
     * @param singleOptions the options, in order
     */
    public DialogSingleOptionInput(@NotNull String label, @NotNull ResolvableInt width, @NotNull ResolvableBoolean labelVisible, @NotNull List<@NotNull SingleOption> singleOptions) {
        super(DialogInputType.SINGLE_OPTION, label);
        this.width = width;
        this.labelVisible = labelVisible;
        this.singleOptions = singleOptions;
    }

    @Override
    public DialogInput build(@NotNull DialogRenderContext<DialogInput, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        Values values = placeholders.values();
        int width = Math.clamp(Resolvable.resolveOrDefault(context, this.width, 200), 1, 1024);
        boolean labelVisible = Resolvable.resolveOrDefault(context, this.labelVisible, true);
        Component label = this.getLabel().render(values, player);
        List<SingleOptionDialogInput.OptionEntry> finalOptions = new ArrayList<>(this.singleOptions.size());
        for (SingleOption option : this.singleOptions) {
            finalOptions.add(SingleOptionDialogInput.OptionEntry.create(
                    option.idTemplate().render(values, player),
                    option.displayTemplate().render(values, player),
                    option.initialValue()));
        }

        return DialogInput.singleOption(Preconditions.checkNotNull(this.key, "Key cannot be null"), width, finalOptions, label, labelVisible);
    }
}
