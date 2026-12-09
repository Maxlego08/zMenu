package fr.maxlego08.menu.api.dialog.button.body;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogBodyType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TemplateList;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A text message in the body of a dialog, its lines joined with new lines.
 */
public class DialogPlainMessageBody extends VanillaDialogBody {
    private final TemplateList messages;
    private final Map<String, TemplateList> localizedMessages;

    /**
     * Creates a message body, compiling its lines.
     *
     * @param messages          the lines of the message
     * @param width             the width, in pixels
     * @param localizedMessages the lines by client locale (such as {@code fr_fr}), used instead of {@code messages}
     *                          for those players; null for none
     */
    public DialogPlainMessageBody(List<String> messages, int width, @Nullable Map<String, List<String>> localizedMessages) {
        super(DialogBodyType.PLAIN_MESSAGE, width);
        this.messages = TextService.get().flow().compileList(messages);
        if (localizedMessages != null) {
            Map<String, TemplateList> localized = new HashMap<>(localizedMessages.size());
            localizedMessages.forEach((locale, lines) -> localized.put(locale, TextService.get().flow().compileList(lines)));
            this.localizedMessages = Map.copyOf(localized);
        } else {
            this.localizedMessages = Map.of();
        }
    }

    @Override
    public DialogBody build(@NotNull DialogRenderContext<DialogBody, DialogInventory, MetaUpdater, MenuPlugin> context) {
        Player player = context.getPlayer();
        Placeholders placeholders = context.getPlaceholders();

        List<Component> components = this.localizedMessages.getOrDefault(player.getLocale(), this.messages).render(placeholders.values(), player);

        Component finalComponent;
        if (components.size() == 1) {
            finalComponent = components.getFirst();
        } else {
            finalComponent = Component.join(JoinConfiguration.newlines(), components);
        }
        return DialogBody.plainMessage(finalComponent, this.width);
    }
}
