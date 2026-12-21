package fr.maxlego08.menu.api.action.data;

import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.variable.VariableScope;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Represents an action associated with player data.
 */
public interface ActionPlayerData extends SectionSerializable {

    /**
     * Gets the unique key for the action. Ensure keys are unique.
     *
     * @return The key.
     */
    @NotNull
    String getKey();

    /**
     * Gets the type of action.
     *
     * @return The {@link ActionPlayerDataType}.
     */
    @NotNull
    ActionPlayerDataType getType();

    /**
     * Gets the value associated with the action.
     *
     * @return The value.
     */
    @Nullable
    Object getValue();

    /**
     * Gets the number of seconds until the data expires. Use 0 for no expiration.
     *
     * @return The expiration time in seconds.
     */
    @NotNull
    String getSeconds();

    /**
     * Tells whether the value is a math expression.
     *
     * @return true when the value is a math expression evaluated before it is stored
     */
    default boolean isMathExpression() {
        return false;
    }

    /**
     * Gets the scope of the variable.
     *
     * @return who the value belongs to: the player (default), this server, or every server
     */
    @NotNull
    default VariableScope getScope() {
        return VariableScope.PLAYER;
    }

    /**
     * Writes this data action in the format the data loader reads. Values equal to their default are left out.
     *
     * @param section The section to write into.
     */
    @Override
    default void serialize(@NotNull ConfigurationSection section) {
        section.set("type", this.getType().name());
        section.set("key", this.getKey());
        section.set("value", this.getValue());
        if (!"0".equals(this.getSeconds())) section.set("seconds", this.getSeconds());
        if (this.isMathExpression()) section.set("math", true);
        if (this.getScope() != VariableScope.PLAYER) section.set("scope", this.getScope().id());
    }

    /**
     * Runs the action on the variable of its {@link #getScope() scope}, for a player.
     *
     * @param player       the player the action runs for
     * @param placeholders the values the key, the value and the seconds are read with
     */
    void execute(@NotNull Player player, @NotNull Placeholders placeholders);
}
