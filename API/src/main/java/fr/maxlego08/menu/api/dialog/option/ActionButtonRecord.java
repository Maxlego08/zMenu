package fr.maxlego08.menu.api.dialog.option;

import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.dialog.option.ZDialogAction;
import fr.robie.minimessageflow.Template;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A dialog's action button: its label and tooltip compiled once, its width and its action.
 */
public final class ActionButtonRecord {

    private final Template label;
    private final Template tooltip;
    private final int width;
    private final ZDialogAction action;

    /**
     * Creates a button, compiling its texts.
     *
     * @param label   the button text
     * @param tooltip the text shown when the button is hovered, empty for none
     * @param width   the button width, in pixels, from 1 to 1024
     * @param action  what a click does
     */
    public ActionButtonRecord(@NotNull String label, @NotNull String tooltip, int width, @NotNull ZDialogAction action) {
        this(TextService.get().flow().compile(Objects.requireNonNull(label, "label cannot be null")),
                TextService.get().flow().compile(Objects.requireNonNull(tooltip, "tooltip cannot be null")), width, action);
    }

    private ActionButtonRecord(@NotNull Template label, @NotNull Template tooltip, int width, @NotNull ZDialogAction action) {
        this.label = label;
        this.tooltip = tooltip;
        this.width = width;
        this.action = Objects.requireNonNull(action, "action cannot be null");
    }

    /**
     * Returns the compiled label.
     *
     * @return the button's text
     */
    public @NotNull Template labelTemplate() {
        return this.label;
    }

    /**
     * Returns the compiled tooltip.
     *
     * @return the text shown when the button is hovered; its source is empty for none
     */
    public @NotNull Template tooltipTemplate() {
        return this.tooltip;
    }

    /**
     * Returns the width of the button.
     *
     * @return the width, in pixels
     */
    public int width() {
        return this.width;
    }

    /**
     * Returns what a click does.
     *
     * @return the action
     */
    public @NotNull ZDialogAction action() {
        return this.action;
    }

    /**
     * Copies this button with another label.
     *
     * @param label the new label as written
     * @return this button with another label, the rest kept as it is
     */
    public @NotNull ActionButtonRecord withLabel(@NotNull String label) {
        return new ActionButtonRecord(TextService.get().flow().compile(label), this.tooltip, this.width, this.action);
    }

    /**
     * Copies this button with another tooltip.
     *
     * @param tooltip the new tooltip as written
     * @return this button with another tooltip, the rest kept as it is
     */
    public @NotNull ActionButtonRecord withTooltip(@NotNull String tooltip) {
        return new ActionButtonRecord(this.label, TextService.get().flow().compile(tooltip), this.width, this.action);
    }

    /**
     * Copies this button with another width.
     *
     * @param width the new width, in pixels
     * @return this button with another width, the rest kept as it is
     */
    public @NotNull ActionButtonRecord withWidth(int width) {
        return new ActionButtonRecord(this.label, this.tooltip, width, this.action);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ActionButtonRecord button && this.width == button.width
                && this.label.source().equals(button.label.source()) && this.tooltip.source().equals(button.tooltip.source())
                && this.action.equals(button.action);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.label.source(), this.tooltip.source(), this.width, this.action);
    }

    @Override
    public String toString() {
        return "ActionButtonRecord[label=" + this.label.source() + ", tooltip=" + this.tooltip.source() + ", width=" + this.width + ", action=" + this.action + "]";
    }
}
