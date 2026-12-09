package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Builds a text {@link Setting}. Created by {@link Setting#text(String)}.
 */
public final class TextSettingBuilder extends SettingBuilder<String, TextSettingBuilder> {

    TextSettingBuilder(@NotNull String id) {
        super(id, SettingTypes.STRING);
    }

    @Override
    protected @NotNull TextSettingBuilder self() {
        return this;
    }

    /**
     * Bounds the length of the text.
     *
     * @param maxLength the largest number of characters, checked and given to editors ({@link SettingAttribute#MAX_LENGTH})
     * @return this builder
     */
    @Contract("_ -> this")
    @NotNull
    public TextSettingBuilder maxLength(int maxLength) {
        return this.validate(SettingValidators.maxLength(maxLength)).attribute(SettingAttribute.MAX_LENGTH, maxLength);
    }

    /**
     * Refuses empty and blank texts.
     *
     * @return this builder
     */
    @Contract("-> this")
    @NotNull
    public TextSettingBuilder notBlank() {
        return this.validate(SettingValidators.notBlank());
    }

    /**
     * Requires the text to match a pattern.
     *
     * @param regex       the pattern the whole text must match
     * @param description what the pattern means, for the problem ("a host name")
     * @return this builder
     */
    @Contract("_, _ -> this")
    @NotNull
    public TextSettingBuilder matches(@NotNull String regex, @NotNull String description) {
        return this.validate(SettingValidators.matches(regex, description));
    }

    /**
     * Edits the text on several lines ({@link SettingAttribute#MULTILINE}).
     *
     * @return this builder
     */
    @Contract("-> this")
    @NotNull
    public TextSettingBuilder multiline() {
        return this.attribute(SettingAttribute.MULTILINE, true);
    }
}
