package fr.maxlego08.menu.api.menu.option;

/**
 * How a text typed by a player (an anvil rename) changed from one value to the next.
 *
 * @param type        the kind of change
 * @param oldText     the text before
 * @param newText     the text after
 * @param changedChar the character added or removed, null for the other kinds
 */
public record TextChange(
        TextChangeType type,
        String oldText,
        String newText,
        Character changedChar
) {
    /**
     * Compares two texts. A change is {@link TextChangeType#ADDED} or {@link TextChangeType#REMOVED} only for one
     * character at the end.
     *
     * @param oldText the text before
     * @param newText the text after
     * @return the change
     */
    public static TextChange compute(String oldText, String newText) {
        if (oldText.equals(newText))
            return new TextChange(TextChangeType.EQUAL, oldText, newText, null);
        if (newText.isEmpty())
            return new TextChange(TextChangeType.CLEARED, oldText, newText, null);

        int delta = newText.length() - oldText.length();

        if (delta == 1 && newText.startsWith(oldText))
            return new TextChange(TextChangeType.ADDED, oldText, newText, newText.charAt(newText.length() - 1));

        if (delta == -1 && oldText.startsWith(newText))
            return new TextChange(TextChangeType.REMOVED, oldText, newText, oldText.charAt(oldText.length() - 1));

        return new TextChange(TextChangeType.REPLACED, oldText, newText, null);
    }
}