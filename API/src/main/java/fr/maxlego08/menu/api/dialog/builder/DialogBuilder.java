package fr.maxlego08.menu.api.dialog.builder;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * A dialog written in code, as the YAML section of a dialog file. Register it with
 * {@code DialogService#register(plugin, name, supplier)}, or ship it as a default file with
 * {@code DialogService#registerDefault}.
 *
 * <pre>{@code
 * ConfigurationSection homes = DialogBuilder.multiAction("<gold>Your homes")
 *     .canvas(CanvasBodyBuilder.builder(220, 120)
 *         .fallback("<gray>Load the server pack to see your homes")
 *         .add(Canvas.panel("bg").texture("panels/frame").border(4).at(0, 0).size(220, 120))
 *         .add(Canvas.list("homes").source("myhomes:homes").perPage(5).at(10, 20).slot(200, 16)
 *             .template(Canvas.row("home")
 *                 .add(Canvas.item("icon").fromEntry())
 *                 .add(Canvas.text("name").text("<white>%entry_name%"))
 *                 .add(Canvas.button("go").text("<green>Go").size(30, 12)))
 *             .previous(10, 100, 30, 12, "«").next(180, 100, 30, 12, "»")))
 *     .exitButton(button -> button.label("<gray>Close"))
 *     .toSection();
 * }</pre>
 *
 * @since 1.2.0.0
 */
public final class DialogBuilder extends SectionBuilder<DialogBuilder> {

    private DialogBuilder(@NotNull String type, @NotNull String name) {
        this.set("name", name);
        this.set("type", type);
    }

    /**
     * Starts a dialog of any type.
     *
     * @param type a dialog type, as {@code type} in YAML ({@code notice}, {@code confirmation},
     *             {@code multi_action}, {@code server_links}, {@code dialog_list})
     * @param name the title, MiniMessage
     * @return a new dialog
     */
    public static @NotNull DialogBuilder of(@NotNull String type, @NotNull String name) {
        return new DialogBuilder(type, name);
    }

    /**
     * Starts a {@code notice} dialog.
     *
     * @param name the title, MiniMessage
     * @return a dialog with one button, see {@link #notice(UnaryOperator)}
     */
    public static @NotNull DialogBuilder notice(@NotNull String name) {
        return of("notice", name);
    }

    /**
     * Starts a {@code confirmation} dialog.
     *
     * @param name the title, MiniMessage
     * @return a dialog with two buttons, see {@link #yes(UnaryOperator)} and {@link #no(UnaryOperator)}
     */
    public static @NotNull DialogBuilder confirmation(@NotNull String name) {
        return of("confirmation", name);
    }

    /**
     * Starts a {@code multi_action} dialog.
     *
     * @param name the title, MiniMessage
     * @return a dialog with a list of buttons, see {@link #action(String, UnaryOperator)}
     */
    public static @NotNull DialogBuilder multiAction(@NotNull String name) {
        return of("multi_action", name);
    }

    private static @NotNull DialogButtonBuilder button(@NotNull UnaryOperator<DialogButtonBuilder> button) {
        return button.apply(DialogButtonBuilder.builder());
    }

    /**
     * Sets the external title.
     *
     * @param externalTitle the text of the button opening this dialog from a {@code dialog_list}
     * @return this builder
     */
    public @NotNull DialogBuilder externalTitle(@NotNull String externalTitle) {
        return this.set("external-title", externalTitle);
    }

    /**
     * Sets whether the escape key closes the dialog.
     *
     * @param canClose false so the escape key does not close the dialog
     * @return this builder
     */
    public @NotNull DialogBuilder canCloseWithEscape(boolean canClose) {
        return this.set("can-close-with-escape", canClose);
    }

    /**
     * Sets the after action.
     *
     * @param afterAction what a click on a button does to the dialog: {@code CLOSE}, {@code NONE} or
     *                    {@code WAIT_FOR_RESPONSE}
     * @return this builder
     */
    public @NotNull DialogBuilder afterAction(@NotNull String afterAction) {
        return this.set("after-action", afterAction);
    }

    /**
     * Sets the open actions.
     *
     * @param actions zMenu actions run when the dialog opens, each a map as written in YAML
     * @return this builder
     */
    public @NotNull DialogBuilder openActions(@NotNull List<? extends Map<String, ?>> actions) {
        return this.set("open-actions", actions);
    }

    /**
     * Sets the close actions.
     *
     * @param actions zMenu actions run when the dialog closes, each a map as written in YAML
     * @return this builder
     */
    public @NotNull DialogBuilder closeActions(@NotNull List<? extends Map<String, ?>> actions) {
        return this.set("close-actions", actions);
    }

    /**
     * Adds a body part: a canvas, a message, an item.
     *
     * @param key  its key under {@code body}
     * @param body its section, with its {@code type}
     * @return this builder
     */
    public @NotNull DialogBuilder body(@NotNull String key, @NotNull SectionBuilder<?> body) {
        return this.set("body." + key, body);
    }

    /**
     * Adds a canvas to the body, under the key {@code canvas}.
     *
     * @param canvas the canvas
     * @return this builder
     */
    public @NotNull DialogBuilder canvas(@NotNull CanvasBodyBuilder canvas) {
        return this.body("canvas", canvas);
    }

    /**
     * Adds an input.
     *
     * @param key   its key, the placeholder its value is given as in the button actions
     * @param input its section, with its {@code type}
     * @return this builder
     */
    public @NotNull DialogBuilder input(@NotNull String key, @NotNull SectionBuilder<?> input) {
        return this.set("inputs." + key, input);
    }

    /**
     * Sets the button of a notice.
     *
     * @param button the button of a {@code notice} dialog
     * @return this builder
     */
    public @NotNull DialogBuilder notice(@NotNull UnaryOperator<DialogButtonBuilder> button) {
        return this.set("notice", button(button));
    }

    /**
     * Sets the yes button of a confirmation.
     *
     * @param button the yes button of a {@code confirmation} dialog
     * @return this builder
     */
    public @NotNull DialogBuilder yes(@NotNull UnaryOperator<DialogButtonBuilder> button) {
        return this.set("confirmation.yes", button(button));
    }

    /**
     * Sets the no button of a confirmation.
     *
     * @param button the no button of a {@code confirmation} dialog
     * @return this builder
     */
    public @NotNull DialogBuilder no(@NotNull UnaryOperator<DialogButtonBuilder> button) {
        return this.set("confirmation.no", button(button));
    }

    /**
     * Adds a button to a multi action dialog.
     *
     * @param key    the key of the button, given to the response handlers
     * @param button a button of a {@code multi_action} dialog
     * @return this builder
     */
    public @NotNull DialogBuilder action(@NotNull String key, @NotNull UnaryOperator<DialogButtonBuilder> button) {
        return this.set("multi-actions." + key, button(button));
    }

    /**
     * Sets the exit button.
     *
     * @param button the button closing a {@code multi_action} or {@code dialog_list} dialog
     * @return this builder
     */
    public @NotNull DialogBuilder exitButton(@NotNull UnaryOperator<DialogButtonBuilder> button) {
        return this.set("exit-button", button(button));
    }
}
