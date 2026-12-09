package fr.maxlego08.menu.api.dialog.button.body;

import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.dialog.DialogBodyType;

/**
 * A body element built into one of Paper's dialog bodies.
 */
public abstract class VanillaDialogBody extends BodyButton {
    /**
     * The kind of the body element.
     */
    protected final DialogBodyType bodyType;
    /**
     * The width of the body element, in pixels.
     */
    protected final int width;

    /**
     * Creates a body element.
     *
     * @param bodyType the kind of the body element
     * @param width    the width, in pixels
     */
    public VanillaDialogBody(DialogBodyType bodyType, int width) {
        this.bodyType = bodyType;
        this.width = width;
    }
}
