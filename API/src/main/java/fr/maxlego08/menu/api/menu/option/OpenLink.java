package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.text.Placeholders;
import net.kyori.adventure.text.event.ClickEvent.Action;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * <p>Sends a message and opens a link.</p>
 * <p>For servers that are in 1.17+ it is advisable to use the <a href="https://docs.advntr.dev/minimessage/index.html">MiniMessage</a> format</p>
 */
public interface OpenLink extends SectionSerializable {

    /**
     * Returns the action that will be performed on the click
     *
     * @return action
     */
    @Nullable
    Action getAction();

    /**
     * Returns the message that will be displayed
     *
     * @return message
     */
    @Nullable
    String getMessage();

    /**
     * Returns the value to be used for the click
     *
     * @return string
     */
    @Nullable
    String getLink();

    /**
     * Returns the value that will be replaced
     *
     * @return replace
     */
    @Nullable
    String getReplace();

    /**
     * Returns the hover text of the link.
     *
     * @return the lines of the hover text, null for none
     */
    @Nullable
    List<String> getHover();

    /**
     * Allows you to send messages to a player
     *
     * @param player The players
     * @param strings list of messages
     */
    void send(@NotNull Player player,@NotNull List<String> strings);

    /**
     * Sends messages to a player, with the values of the menu.
     *
     * @param player       the player
     * @param strings      the messages
     * @param placeholders the values
     */
    default void send(@NotNull Player player, @NotNull List<String> strings, @NotNull Placeholders placeholders) {
        this.send(player, strings);
    }

    /**
     * Allows to know if the object is valid
     *
     * @return boolean
     */
    boolean isValid();

    /**
     * Writes this link in the format the link loader reads.
     *
     * @param section The section to write into.
     */
    @Override
    default void serialize(@NotNull ConfigurationSection section) {
        Action action = this.getAction();
        section.set("action", action == null ? Action.OPEN_URL.name() : action.name());
        section.set("link", this.getLink());
        section.set("message", this.getMessage());
        section.set("replace", this.getReplace());
        section.set("hover", this.getHover());
    }

}
