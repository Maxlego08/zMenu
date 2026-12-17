package fr.maxlego08.menu.dialog.action;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.button.DialogButton;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.dialog.option.ZDialogAction;
import fr.robie.minimessageflow.TextTemplate;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ZStaticOpenUrlDialogAction implements ZDialogAction {
    private final @NotNull TextTemplate url;

    public ZStaticOpenUrlDialogAction(@NotNull String url) {
        this.url = TextService.get().flow().compileText(url);
    }

    @Override
    public DialogAction build(@NotNull List<@NotNull DialogInput> inputs, @NotNull Player player, @NotNull MenuPlugin plugin, @NotNull MenuView inventoryEngine, @Nullable DialogButton<?> button, @NotNull Placeholders placeholders) {
        return DialogAction.staticAction(ClickEvent.openUrl(this.url.render(placeholders.values(), player)));
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ZStaticOpenUrlDialogAction action && this.url.source().equals(action.url.source());
    }

    @Override
    public int hashCode() {
        return this.url.source().hashCode();
    }
}
