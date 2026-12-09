package fr.maxlego08.menu.api.dialog.option;

import org.jetbrains.annotations.NotNull;

/**
 * One button of a {@code dialog_list} dialog.
 *
 * @param reference the zMenu dialog name ({@code name} or {@code plugin:name}) or the namespaced key of a registry dialog
 * @param source    where the reference is looked up
 */
public record DialogListEntry(@NotNull String reference, @NotNull Source source) {

    /**
     * Creates an entry for a dialog loaded by zMenu.
     *
     * @param name the dialog name, {@code name} or {@code plugin:name}
     * @return the entry
     */
    public static DialogListEntry dialog(@NotNull String name) {
        return new DialogListEntry(name, Source.ZMENU);
    }

    /**
     * Creates an entry for a dialog of the server's dialog registry.
     *
     * @param key the namespaced key of the dialog, such as {@code minecraft:server_links}
     * @return the entry
     */
    public static DialogListEntry registry(@NotNull String key) {
        return new DialogListEntry(key, Source.REGISTRY);
    }

    /**
     * Where the reference of an entry is looked up.
     */
    public enum Source {
        /**
         * A dialog loaded by zMenu, found with {@code DialogManager#getDialog(String)}.
         */
        ZMENU,
        /**
         * A vanilla or datapack dialog from the server's dialog registry, such as {@code minecraft:server_links}.
         */
        REGISTRY
    }
}
