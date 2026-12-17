package fr.maxlego08.menu.api.dialog.button.body;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogBodyType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TemplateList;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.body.PlainMessageDialogBody;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The item of the button, shown in the body of a dialog with an optional description next to it.
 */
public class DialogItemBody extends VanillaDialogBody {
    private static final int DEFAULT_SIZE = 128;
    private static final int DEFAULT_DESCRIPTION_WIDTH = 512;
    private final TemplateList descriptionMessages;
    private final ResolvableInt descriptionWidth;
    private final ResolvableBoolean showDecorations;
    private final ResolvableBoolean showTooltip;
    private final ResolvableInt itemWidth;
    private final ResolvableInt height;

    /**
     * Creates an item body with fixed values.
     *
     * @param descriptionMessages the lines of the description, empty for none
     * @param descriptionWidth    the width of the description, in pixels
     * @param showDecoration      whether the item count and durability bar are drawn
     * @param showTooltip         whether the item tooltip is shown on hover
     * @param width               the width of the item, in pixels
     * @param height              the height of the item, in pixels
     */
    public DialogItemBody(
            @NotNull List<@NotNull String> descriptionMessages,
            int descriptionWidth,
            boolean showDecoration,
            boolean showTooltip,
            int width,
            int height
    ) {
        this(descriptionMessages, ResolvableInt.of(descriptionWidth), ResolvableBoolean.of(showDecoration), ResolvableBoolean.of(showTooltip),
                ResolvableInt.of(width), ResolvableInt.of(height));
    }

    /**
     * Creates an item body whose values may be placeholders, resolved each time the dialog opens; a value that cannot
     * be resolved falls back to 512 for the description width, 128 for the item size and true for the flags.
     *
     * @param descriptionMessages the lines of the description, empty for none
     * @param descriptionWidth    the width of the description, in pixels
     * @param showDecoration      whether the item count and durability bar are drawn
     * @param showTooltip         whether the item tooltip is shown on hover
     * @param width               the width of the item, in pixels
     * @param height              the height of the item, in pixels
     */
    public DialogItemBody(
            @NotNull List<@NotNull String> descriptionMessages,
            @NotNull ResolvableInt descriptionWidth,
            @NotNull ResolvableBoolean showDecoration,
            @NotNull ResolvableBoolean showTooltip,
            @NotNull ResolvableInt width,
            @NotNull ResolvableInt height
    ) {
        super(DialogBodyType.ITEM, DEFAULT_SIZE);
        this.descriptionMessages = TextService.get().flow().compileList(descriptionMessages);
        this.descriptionWidth = descriptionWidth;
        this.showDecorations = showDecoration;
        this.showTooltip = showTooltip;
        this.itemWidth = width;
        this.height = height;
    }

    @Override
    public DialogBody build(@NotNull DialogRenderContext<DialogBody, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        MenuItem menuItemStack = this.getItemStack();
        if (menuItemStack == null) {
            return null;
        }
        ItemStack itemStack = menuItemStack.build(player, this.isUseCache(), placeholders);
        if (itemStack == null) {
            return null;
        }
        PlainMessageDialogBody description = null;
        if (!this.descriptionMessages.isEmpty()) {
            List<Component> descComponents = this.descriptionMessages.render(placeholders.values(), player);

            Component finalDescComponent;
            if (descComponents.size() == 1) {
                finalDescComponent = descComponents.getFirst();
            } else {
                finalDescComponent = Component.join(JoinConfiguration.newlines(), descComponents);

            }

            description = DialogBody.plainMessage(finalDescComponent, Resolvable.resolveOrDefault(context, this.descriptionWidth, DEFAULT_DESCRIPTION_WIDTH));
        }
        return DialogBody.item(
                itemStack,
                description,
                Resolvable.resolveOrDefault(context, this.showDecorations, true),
                Resolvable.resolveOrDefault(context, this.showTooltip, true),
                Resolvable.resolveOrDefault(context, this.itemWidth, DEFAULT_SIZE),
                Resolvable.resolveOrDefault(context, this.height, DEFAULT_SIZE)
        );
    }
}
