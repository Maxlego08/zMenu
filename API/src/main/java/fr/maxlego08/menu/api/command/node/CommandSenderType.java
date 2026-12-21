package fr.maxlego08.menu.api.command.node;

/**
 * Who may run a YAML command node, written {@code sender: any | player | console}.
 */
public enum CommandSenderType {
    /**
     * Players and the console.
     */
    ANY,
    /**
     * Players only.
     */
    PLAYER,
    /**
     * The console only.
     */
    CONSOLE
}
