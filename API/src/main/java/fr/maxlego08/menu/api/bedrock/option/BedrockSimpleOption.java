package fr.maxlego08.menu.api.bedrock.option;

import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * An option of a Bedrock dropdown: its name, compiled once.
 */
public final class BedrockSimpleOption {

    private final Template optionName;
    private final boolean initialValue;
    private final @Nullable String id;

    /**
     * Creates an option without id: the answer is its index.
     *
     * @param optionName   the name shown, compiled once by the text engine
     * @param initialValue whether the option is selected first
     */
    public BedrockSimpleOption(@NotNull String optionName, boolean initialValue) {
        this(optionName, initialValue, null);
    }

    /**
     * Creates an option.
     *
     * @param optionName   the name shown, compiled once by the text engine
     * @param initialValue whether the option is selected first
     * @param id           the answer given when the option is chosen, or null for its index
     */
    public BedrockSimpleOption(@NotNull String optionName, boolean initialValue, @Nullable String id) {
        Objects.requireNonNull(optionName, "optionName cannot be null");
        this.optionName = TextService.get().flow().compile(optionName);
        this.initialValue = initialValue;
        this.id = id;
    }

    /**
     * Returns the answer given when this option is chosen.
     *
     * @return the id, or null when the answer is the option's index
     */
    public @Nullable String id() {
        return this.id;
    }

    /**
     * Returns the option's name template.
     *
     * @return the name shown for the option
     */
    public @NotNull Template optionNameTemplate() {
        return this.optionName;
    }

    /**
     * Tells whether the option is selected first.
     *
     * @return true when it is the initial selection
     */
    public boolean initialValue() {
        return this.initialValue;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BedrockSimpleOption option && this.initialValue == option.initialValue
                && this.optionName.source().equals(option.optionName.source()) && Objects.equals(this.id, option.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.optionName.source(), this.initialValue, this.id);
    }

    @Override
    public String toString() {
        return "BedrockSimpleOption[optionName=" + this.optionName.source() + ", initialValue=" + this.initialValue + ", id=" + this.id + "]";
    }
}
