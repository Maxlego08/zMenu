package fr.maxlego08.menu.api.dialog.button.body;

import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.dialog.DialogBodyType;

public abstract class VanillaDialogBody extends BodyButton {
    protected final DialogBodyType bodyType;
    protected final int width;

    public VanillaDialogBody(DialogBodyType bodyType, int width) {
        this.bodyType = bodyType;
        this.width = width;
    }
}
