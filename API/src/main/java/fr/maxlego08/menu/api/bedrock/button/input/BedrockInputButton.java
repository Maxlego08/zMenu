package fr.maxlego08.menu.api.bedrock.button.input;

import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.button.Button;
import org.geysermc.cumulus.component.Component;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A component of a custom Bedrock form, whose answer is stored under a key.
 */
public abstract class BedrockInputButton extends Button {
    /**
     * The key the player's answer is stored under.
     */
    protected String key;

    /**
     * Returns the key the player's answer is stored under.
     *
     * @return the key
     */
    @Contract(pure = true)
    @NotNull
    public String getKey() {
        return this.key;
    }

    /**
     * Sets the key the player's answer is stored under.
     *
     * @param key the key
     * @return this button
     */
    @Contract("_ -> this")
    public BedrockInputButton setKey(@NotNull String key) {
        this.key = key;
        return this;
    }

    /**
     * Builds the component of the form.
     *
     * @param context the render context
     * @return the component, or null to leave it out (the default)
     */
    public Component build(@NotNull BedrockRenderContext<Component> context) {
        return null;
    }

    /**
     * Called when the form is rendered. Does nothing by default.
     *
     * @param context the render context
     */
    public void onRender(@NotNull BedrockRenderContext<Component> context) {

    }

    /**
     * The answers of a choice component, by index: a chosen option gives its id instead of its index.
     *
     * @return the ids, or null when the answer is the index (the default)
     */
    public @Nullable List<String> choiceIds() {
        return null;
    }
}
