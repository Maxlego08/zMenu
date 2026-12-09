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

public class ZStaticSuggestCommandDialogAction implements ZDialogAction {
    private final @NotNull TextTemplate command;

    public ZStaticSuggestCommandDialogAction(@NotNull String command) {
        this.command = TextService.get().flow().compileText(command);
    }

    @Override
    public DialogAction build(@NotNull List<@NotNull DialogInput> inputs, @NotNull Player player, @NotNull MenuPlugin plugin, @NotNull MenuView inventoryEngine, @Nullable DialogButton<?> button, @NotNull Placeholders placeholders) {
        return DialogAction.staticAction(ClickEvent.suggestCommand(this.command.render(placeholders.values(), player)));
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ZStaticSuggestCommandDialogAction action && this.command.source().equals(action.command.source());
    }

    @Override
    public int hashCode() {
        return this.command.source().hashCode();
    }
}
