package fr.maxlego08.menu.api.dialog.builder;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * A button of a dialog footer ({@code notice}, {@code confirmation.yes}, a {@code multi-actions} entry,
 * {@code exit-button}): a label, a tooltip, a width and zMenu actions run on a click ({@code custom-click}).
 *
 * <pre>{@code
 * DialogButtonBuilder.builder().label("<gray>Close").width(120)
 *     .actions(List.of(Map.of("type", "message", "messages", List.of("Bye"))));
 * }</pre>
 * A plugin reacts to the click with {@code DialogHandlers#onResponse}, by the button's key.
 *
 * @since 1.2.0.0
 */
public final class DialogButtonBuilder extends SectionBuilder<DialogButtonBuilder> {

    private DialogButtonBuilder() {
    }

    /**
     * Starts a button.
     *
     * @return a new button
     */
    public static @NotNull DialogButtonBuilder builder() {
        return new DialogButtonBuilder();
    }

    /**
     * Sets the label.
     *
     * @param label the text of the button, MiniMessage
     * @return this builder
     */
    public @NotNull DialogButtonBuilder label(@NotNull String label) {
        return this.set("label", label);
    }

    /**
     * Sets the tooltip.
     *
     * @param tooltip the tooltip, MiniMessage
     * @return this builder
     */
    public @NotNull DialogButtonBuilder tooltip(@NotNull String tooltip) {
        return this.set("tooltip", tooltip);
    }

    /**
     * Sets the width.
     *
     * @param width the width in pixels, from 1 to 1024
     * @return this builder
     */
    public @NotNull DialogButtonBuilder width(int width) {
        return this.set("width", width);
    }

    /**
     * Sets the actions of a click.
     *
     * @param actions zMenu actions, each a map as written in YAML ({@code type}, then its keys), run on a click
     * @return this builder
     */
    public @NotNull DialogButtonBuilder actions(@NotNull List<? extends Map<String, ?>> actions) {
        return this.set("actions.1.success", actions);
    }
}
