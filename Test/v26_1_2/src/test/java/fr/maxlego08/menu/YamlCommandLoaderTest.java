package fr.maxlego08.menu;

import fr.maxlego08.menu.api.command.node.CommandArgumentDefinition;
import fr.maxlego08.menu.api.command.node.CommandFlagDefinition;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.api.command.node.CommandSenderType;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.command.yaml.YamlCommandLoader;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The command file format of zMenu 1.2.0.0, read by {@link YamlCommandLoader}.
 */
public class YamlCommandLoaderTest {

    private static final File FILE = new File("commands/test.yml");
    private static ZMenuPlugin plugin;

    @BeforeAll
    public static void init() {
        MockBukkit.mock();
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
    }

    @AfterAll
    public static void tearDown() {
        MockBukkit.unmock();
    }

    private static CommandNodeDefinition load(String yaml) throws InventoryException {
        YamlConfiguration configuration = new YamlConfiguration();
        try {
            configuration.loadFromString(yaml);
        } catch (InvalidConfigurationException exception) {
            throw new IllegalArgumentException(exception);
        }
        YamlCommandLoader loader = new YamlCommandLoader(plugin.getInventoryManager().getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE),
                plugin.getButtonManager());
        return loader.load(configuration, "commands.cmd", FILE);
    }

    @Test
    public void loadsAFullNode() throws InventoryException {
        CommandNodeDefinition node = load("""
                commands:
                  cmd:
                    name: Punish
                    aliases: [sanction]
                    description: Punish a player
                    permission: admin.punish
                    deny-message: "<red>No"
                    sender: player
                    usage: "/punish <target>"
                    arguments:
                      - name: target
                        type: word
                      - name: days
                        type: integer
                        min: 1
                        optional: true
                        default: "7"
                        suggestions:
                          "1": "One day"
                          "7": ""
                    flags:
                      - name: silent
                        aliases: [s]
                      - name: count
                        type: integer
                        default: "1"
                    executes:
                      inventory: punish_menu
                      actions:
                        - type: message
                          messages: ["hi"]
                    sub-commands:
                      history:
                        executes:
                          inventory: history
                """);

        assertEquals("punish", node.name());
        assertEquals(List.of("sanction"), node.aliases());
        assertEquals("Punish a player", node.description());
        assertEquals("admin.punish", node.permission());
        assertEquals("<red>No", node.denyMessage());
        assertEquals(CommandSenderType.PLAYER, node.sender());
        assertEquals("/punish <target>", node.usage());

        assertEquals(2, node.arguments().size());
        CommandArgumentDefinition days = node.arguments().get(1);
        assertEquals("integer", days.type().getType());
        assertTrue(days.optional());
        assertEquals("7", days.defaultValue());
        assertEquals(1, days.options().getInt("min"));
        assertEquals(Map.of("1", "One day", "7", ""), days.suggestions());

        CommandFlagDefinition silent = node.flags().getFirst();
        assertTrue(silent.isSwitch());
        assertEquals(List.of("s"), silent.aliases());
        assertFalse(node.flags().get(1).isSwitch());

        assertNotNull(node.executes());
        assertEquals("punish_menu", node.executes().inventory());
        assertEquals(1, node.executes().actions().size());

        CommandNodeDefinition history = node.subCommands().getFirst();
        assertEquals("history", history.name());
        assertEquals(CommandSenderType.ANY, history.sender());
        assertNull(history.permission());
    }

    @Test
    public void groupNodeNeedsNoExecutes() throws InventoryException {
        CommandNodeDefinition node = load("""
                commands:
                  cmd:
                    sub-commands:
                      a:
                        executes:
                          inventory: a
                """);
        assertEquals("cmd", node.name());
        assertNull(node.executes());
    }

    @ParameterizedTest
    @CsvSource({
            "command: punish, use name",
            "console-can-use: true, use sender",
            "inventory: menu, use executes.inventory",
            "actions-requirements: {}, use executes.requirements"
    })
    public void oldNodeKeysAreRefused(String line, String hint) {
        InventoryException exception = assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    %s
                    executes:
                      inventory: menu
                """.formatted(line)));
        assertTrue(exception.getMessage().contains(hint), exception.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
            "is-required: false, use optional",
            "auto-completion: [a], use suggestions",
            "default-value: a, use default",
            "perform-main-action: false, a sub-command"
    })
    public void oldArgumentKeysAreRefused(String line, String hint) {
        InventoryException exception = assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - name: a
                        %s
                    executes:
                      inventory: menu
                """.formatted(line)));
        assertTrue(exception.getMessage().contains(hint), exception.getMessage());
    }

    @Test
    public void oldStringArgumentIsRefused() {
        InventoryException exception = assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - "target,true,menu"
                    executes:
                      inventory: menu
                """));
        assertTrue(exception.getMessage().contains("removed"), exception.getMessage());
    }

    @Test
    public void renamedTypeIsRefusedWithItsNewName() {
        InventoryException exception = assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - name: target
                        type: online-player
                    executes:
                      inventory: menu
                """));
        assertTrue(exception.getMessage().contains("use player"), exception.getMessage());
    }

    @Test
    public void unknownKeyIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    permision: typo
                    executes:
                      inventory: menu
                """));
    }

    @Test
    public void unknownTypeIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - name: a
                        type: nope
                    executes:
                      inventory: menu
                """));
    }

    @Test
    public void greedyArgumentMustBeLast() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - name: text
                        type: greedy
                      - name: after
                    executes:
                      inventory: menu
                """));
    }

    @Test
    public void requiredAfterOptionalIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - name: a
                        optional: true
                      - name: b
                    executes:
                      inventory: menu
                """));
    }

    @Test
    public void invalidTypeOptionIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    arguments:
                      - name: a
                        type: choice
                    executes:
                      inventory: menu
                """));
    }

    @Test
    public void nodeDoingNothingIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    permission: a
                """));
    }

    @Test
    public void nameWithSpaceIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    name: two words
                    executes:
                      inventory: menu
                """));
    }

    @Test
    public void badSenderIsRefused() {
        assertThrows(InventoryException.class, () -> load("""
                commands:
                  cmd:
                    sender: robots
                    executes:
                      inventory: menu
                """));
    }
}
