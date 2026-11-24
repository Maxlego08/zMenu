package fr.maxlego08.menu.api.dialog.button;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import org.jetbrains.annotations.NotNull;

public abstract class DialogButton<T> extends Button {

    public void onRender(@NotNull DialogRenderContext<T, DialogInventory, MetaUpdater, MenuPlugin> context) {

    }

    public T build(@NotNull DialogRenderContext<T, DialogInventory, MetaUpdater, MenuPlugin> context) {
        return null;
    }
}
