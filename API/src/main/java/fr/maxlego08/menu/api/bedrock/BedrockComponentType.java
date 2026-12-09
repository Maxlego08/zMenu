package fr.maxlego08.menu.api.bedrock;

/**
 * The kinds of component a custom Bedrock form can hold.
 */
public enum BedrockComponentType {
    /**
     * A drop-down list of options.
     */
    DROP_DOWN,
    /**
     * A text field.
     */
    INPUT,
    /**
     * A line of text, without input.
     */
    LABEL,
    /**
     * A slider between two numbers.
     */
    SLIDER,
    /**
     * An on/off switch.
     */
    TOGGLE
}
