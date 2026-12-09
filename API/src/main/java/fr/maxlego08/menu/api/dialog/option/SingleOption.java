package fr.maxlego08.menu.api.dialog.option;

import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * An option of a {@code single_option} dialog input: its id, read as text, and its display, compiled once.
 */
public final class SingleOption {

    private final TextTemplate id;
    private final Template display;
    private final boolean initialValue;

    /**
     * Creates an option, compiling its texts.
     *
     * @param id           the id sent back when the option is chosen
     * @param display      the text shown for the option
     * @param initialValue whether the option is selected when the dialog opens
     */
    public SingleOption(@NotNull String id, @NotNull String display, boolean initialValue) {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(display, "display cannot be null");
        this.id = TextService.get().flow().compileText(id);
        this.display = TextService.get().flow().compile(display);
        this.initialValue = initialValue;
    }

    /**
     * Returns the compiled id.
     *
     * @return the id sent back when the option is chosen, its placeholders only read
     */
    public @NotNull TextTemplate idTemplate() {
        return this.id;
    }

    /**
     * Returns the compiled display.
     *
     * @return the text shown for the option
     */
    public @NotNull Template displayTemplate() {
        return this.display;
    }

    /**
     * Returns whether the option is selected when the dialog opens.
     *
     * @return true if the option is selected first
     */
    public boolean initialValue() {
        return this.initialValue;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof SingleOption option && this.initialValue == option.initialValue
                && this.id.source().equals(option.id.source()) && this.display.source().equals(option.display.source());
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id.source(), this.display.source(), this.initialValue);
    }

    @Override
    public String toString() {
        return "SingleOption[id=" + this.id.source() + ", display=" + this.display.source() + ", initialValue=" + this.initialValue + "]";
    }
}
