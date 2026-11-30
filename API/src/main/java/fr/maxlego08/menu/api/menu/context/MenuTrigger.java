package fr.maxlego08.menu.api.menu.context;

/**
 * What made actions or requirements run.
 *
 * @since 1.2.0.0
 */
public enum MenuTrigger {

    /**
     * A click on a button.
     */
    CLICK,
    /**
     * A menu opening (open requirement, open actions).
     */
    OPEN,
    /**
     * A menu closing (close actions).
     */
    CLOSE,
    /**
     * A button shown or refreshed (view requirements, refresh requirements, conditional names).
     */
    RENDER,
    /**
     * A dialog: its buttons, inputs or canvas.
     */
    DIALOG,
    /**
     * A Bedrock form.
     */
    BEDROCK,
    /**
     * A YAML command.
     */
    COMMAND,
    /**
     * An item: open-with-item, item mechanics.
     */
    ITEM,
    /**
     * A slot animation step.
     */
    ANIMATION,
    /**
     * The text typed in an anvil menu changed (rename requirements, {@code onAnvilTextChange}).
     */
    ANVIL_TEXT,
    /**
     * A menu item used outside its menu was removed ({@code anti-dupe-actions}).
     */
    ANTI_DUPE,
    /**
     * Anything else, such as an addon running actions.
     */
    OTHER
}
