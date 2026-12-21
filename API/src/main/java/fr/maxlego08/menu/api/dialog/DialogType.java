package fr.maxlego08.menu.api.dialog;

/**
 * The kind of a dialog, read from the {@code type} of its file; each one matches a Paper dialog type.
 */
public enum DialogType {
    /**
     * A message with a single action button.
     */
    NOTICE,
    /**
     * A question with a yes and a no button.
     */
    CONFIRMATION,
    /**
     * A list of action buttons, laid out in columns.
     */
    MULTI_ACTION,
    /**
     * The server links sent to the client, shown as buttons.
     */
    SERVER_LINKS,
    /**
     * A list of buttons, each opening another dialog.
     */
    DIALOG_LIST
}
