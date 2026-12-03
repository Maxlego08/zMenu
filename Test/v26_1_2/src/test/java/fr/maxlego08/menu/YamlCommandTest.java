package fr.maxlego08.menu;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.maxlego08.menu.api.command.RegisteredCommand;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.command.yaml.YamlCommandExecutor;
import fr.maxlego08.menu.command.yaml.YamlCommandFactory;
import fr.maxlego08.menu.command.yaml.YamlCommandLoader;
import fr.robie.paperdispatch.command.BaseCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * YAML commands as Brigadier trees: the tree built from a command file, run through a Brigadier dispatcher (MockBukkit
 * does not run the Paper command tree, so the built node is dispatched directly). MockBukkit has no Paper argument
 * types, so these commands use text and number arguments.
 */
public class YamlCommandTest {

    private static final File FILE = new File("commands/test.yml");

    private static ServerMock server;
    private static ZMenuPlugin plugin;

    private PlayerMock player;

    @BeforeAll
    public static void init() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
    }

    @AfterAll
    public static void tearDown() {
        MockBukkit.unmock();
    }

    @BeforeEach
    public void setup() {
        this.player = server.addPlayer("Viewer");
    }

    @AfterEach
    public void cleanup() {
        this.player.disconnect();
    }

    private static CommandNodeDefinition definition(String yaml) {
        YamlConfiguration configuration = new YamlConfiguration();
        try {
            configuration.loadFromString(yaml);
            return new YamlCommandLoader(plugin.getInventoryManager().getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE), plugin.getButtonManager())
                    .load(configuration, "commands.cmd", FILE);
        } catch (InvalidConfigurationException | InventoryException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private static BaseCommand<ZMenuPlugin> build(String yaml) {
        return new YamlCommandFactory(plugin).create(new RegisteredCommand(plugin, definition(yaml), FILE));
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher(String yaml) {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.getRoot().addChild(build(yaml).build());
        return dispatcher;
    }

    private static CommandSourceStack source(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(YamlCommandTest.class.getClassLoader(), new Class<?>[]{CommandSourceStack.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSender", "getExecutor" -> sender;
                    case "getLocation" -> null;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "source of " + sender.getName();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static List<String> messages(PlayerMock player) {
        List<String> messages = new ArrayList<>();
        String message;
        while ((message = player.nextMessage()) != null) messages.add(message);
        return messages;
    }

    private Optional<String> argument(String key) {
        return plugin.getCommandManager().getPlayerArgument(this.player, key);
    }

    private static final String PUNISH = """
            commands:
              cmd:
                name: yamlpunish
                aliases: [ytpunish]
                permission: test.punish
                arguments:
                  - name: target
                  - name: days
                    type: integer
                    min: 1
                    optional: true
                    default: "7"
                  - name: reason
                    type: greedy
                    optional: true
                    suggestions: [cheat, chat, skin]
                flags:
                  - name: silent
                executes:
                  actions: []
                sub-commands:
                  info:
                    arguments:
                      - name: page
                        type: integer
                        optional: true
                        default: "1"
                    executes:
                      actions: []
            """;

    @Test
    public void buildsAReloadableCommandWithItsAliases() {
        BaseCommand<ZMenuPlugin> command = build(PUNISH);
        assertTrue(command.isReloadable());
        assertEquals(List.of("ytpunish"), List.copyOf(command.getAliases()));
        LiteralCommandNode<CommandSourceStack> root = command.build();
        assertEquals("yamlpunish", root.getLiteral());
        assertTrue(root.getChild("info") != null, "sub-commands are literals");
    }

    @Test
    public void permissionWithoutDenyMessageHidesTheCommand() {
        LiteralCommandNode<CommandSourceStack> root = build(PUNISH).build();
        assertFalse(root.canUse(source(this.player)));
        this.player.addAttachment(plugin, "test.punish", true);
        assertTrue(root.canUse(source(this.player)));
    }

    @Test
    public void permissionWithDenyMessageSendsIt() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher("""
                commands:
                  cmd:
                    name: yamldeny
                    permission: test.deny
                    deny-message: "&cNo way"
                    executes:
                      actions: []
                """);
        assertTrue(dispatcher.getRoot().getChild("yamldeny").canUse(source(this.player)));

        messages(this.player);
        assertEquals(0, dispatcher.execute("yamldeny", source(this.player)));
        assertTrue(messages(this.player).stream().anyMatch(message -> message.contains("No way")));
    }

    @Test
    public void storesTypedArgumentsFlagsAndDefaults() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(PUNISH);
        this.player.addAttachment(plugin, "test.punish", true);

        assertEquals(1, dispatcher.execute("yamlpunish Steve 3 cheat on a server", source(this.player)));
        assertEquals(Optional.of("Steve"), this.argument("target"));
        assertEquals(Optional.of("3"), this.argument("days"));
        assertEquals(Optional.of("cheat on a server"), this.argument("reason"));
        assertEquals(Optional.of("false"), this.argument("silent"));

        assertEquals(1, dispatcher.execute("yamlpunish --silent Alex", source(this.player)), "with a greedy argument, flags come first");
        assertEquals(Optional.of("Alex"), this.argument("target"));
        assertEquals(Optional.of("7"), this.argument("days"), "the default value");
        assertEquals(Optional.of("true"), this.argument("silent"));
    }

    @Test
    public void invalidValuesAreRefusedByBrigadier() {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(PUNISH);
        this.player.addAttachment(plugin, "test.punish", true);
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("yamlpunish Steve 0", source(this.player)), "below min");
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("yamlpunish Steve x", source(this.player)), "not a number");
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("yamlpunish", source(this.player)), "missing required argument");
    }

    @Test
    public void subCommandsMatchOnlyInLowerCase() throws Exception {
        CommandDispatcher<CommandSourceStack> group = dispatcher("""
                commands:
                  cmd:
                    name: yamlcase
                    sub-commands:
                      info:
                        executes:
                          actions: []
                """);
        assertThrows(CommandSyntaxException.class, () -> group.execute("yamlcase INFO", source(this.player)));
        assertEquals(1, group.execute("yamlcase info", source(this.player)));

        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(PUNISH);
        this.player.addAttachment(plugin, "test.punish", true);
        dispatcher.execute("yamlpunish info 3", source(this.player));
        assertEquals(Optional.of("3"), this.argument("page"));
        dispatcher.execute("yamlpunish info", source(this.player));
        assertEquals(Optional.of("1"), this.argument("page"));
    }

    @Test
    public void suggestsTheConfiguredValues() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(PUNISH);
        this.player.addAttachment(plugin, "test.punish", true);

        List<String> reasons = dispatcher.getCompletionSuggestions(dispatcher.parse("yamlpunish Steve 3 ch", source(this.player))).get()
                .getList().stream().map(Suggestion::getText).sorted().toList();
        assertEquals(List.of("chat", "cheat"), reasons);
    }

    @Test
    public void lastGivenArgumentRunsItsOwnExecutes() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher("""
                commands:
                  cmd:
                    name: yamlargexec
                    arguments:
                      - name: a
                        optional: true
                        executes:
                          actions:
                            - type: message
                              messages: ["from a"]
                      - name: b
                        optional: true
                        main-executes: false
                        executes:
                          actions:
                            - type: message
                              messages: ["from b"]
                    executes:
                      actions:
                        - type: message
                          messages: ["from main"]
                """);
        messages(this.player);

        dispatcher.execute("yamlargexec", source(this.player));
        assertEquals(List.of("from main"), messages(this.player).stream().filter(message -> message.startsWith("from")).toList());

        dispatcher.execute("yamlargexec x", source(this.player));
        assertEquals(List.of("from a", "from main"), messages(this.player).stream().filter(message -> message.startsWith("from")).toList());

        dispatcher.execute("yamlargexec x y", source(this.player));
        assertEquals(List.of("from b"), messages(this.player).stream().filter(message -> message.startsWith("from")).toList());
    }

    @Test
    public void flagsDriveRequirementsWithoutStoppingTheCommand() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher("""
                commands:
                  cmd:
                    name: yamlflag
                    arguments:
                      - name: target
                    flags:
                      - name: silent
                        aliases: [s]
                      - name: days
                        type: integer
                        default: "7"
                    executes:
                      requirements:
                        announce:
                          requirements:
                            - type: placeholder
                              placeholder: "%silent%"
                              value: "false"
                              action: EQUALS_STRING
                          success:
                            - type: message
                              messages: ["from announce"]
                      actions:
                        - type: message
                          messages: ["from main %days%"]
                """);
        messages(this.player);

        dispatcher.execute("yamlflag Steve", source(this.player));
        assertEquals(List.of("from announce", "from main 7"), messages(this.player).stream().filter(message -> message.startsWith("from")).toList());

        dispatcher.execute("yamlflag Steve -s --days 30", source(this.player));
        assertEquals(List.of("from main 30"), messages(this.player).stream().filter(message -> message.startsWith("from")).toList(),
                "a failed requirement skips its success actions, the command goes on");
    }

    @Test
    public void typedFlagSuggestsTheConfiguredValues() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher("""
                commands:
                  cmd:
                    name: yamlflagsuggest
                    flags:
                      - name: days
                        type: integer
                        suggestions: ["7", "30", "365"]
                    executes:
                      actions: []
                """);
        List<String> suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse("yamlflagsuggest --days 3", source(this.player))).get()
                .getList().stream().map(Suggestion::getText).sorted().toList();
        assertEquals(List.of("30", "365"), suggestions);
    }

    @Test
    public void playerOnlyCommandRefusesTheConsole() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher("""
                commands:
                  cmd:
                    name: yamlplayer
                    sender: player
                    executes:
                      actions: []
                """);
        assertEquals(0, dispatcher.execute("yamlplayer", source(server.getConsoleSender())));
        assertEquals(1, dispatcher.execute("yamlplayer", source(this.player)));
    }

    @Test
    public void groupNodeSendsTheUsageOfItsSubCommands() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher("""
                commands:
                  cmd:
                    name: yamlgroup
                    sub-commands:
                      buy:
                        arguments:
                          - name: item
                        executes:
                          actions: []
                """);
        messages(this.player);
        assertEquals(0, dispatcher.execute("yamlgroup", source(this.player)));
        assertTrue(messages(this.player).stream().anyMatch(message -> message.contains("/yamlgroup buy <item>")));
    }

    @Test
    public void usageListsArgumentsAndFlags() {
        assertEquals(List.of("/yamlpunish <target> [days] [reason] [--silent]", "/yamlpunish info [page]"),
                YamlCommandExecutor.usages(definition(PUNISH), List.of("yamlpunish")));
    }

    @Test
    public void registerAndUnregisterThroughTheCommandManager() {
        ZCommandManager manager = (ZCommandManager) plugin.getCommandManager();
        RegisteredCommand command = manager.register(plugin, definition("""
                commands:
                  cmd:
                    name: yamlregistered
                    executes:
                      actions: []
                """));

        BaseCommand<ZMenuPlugin> built = manager.getBuiltCommand(command).orElseThrow();
        assertTrue(plugin.getCommandDispatchManager().isRegistered(built));
        assertTrue(manager.getCommand("yamlregistered").isPresent());

        manager.unregister(command);
        assertFalse(plugin.getCommandDispatchManager().isRegistered(built));
        assertTrue(manager.getCommand("yamlregistered").isEmpty());
    }

    @Test
    public void aYamlCommandCannotReplaceZm() {
        ZCommandManager manager = (ZCommandManager) plugin.getCommandManager();
        RegisteredCommand command = manager.register(plugin, definition("""
                commands:
                  cmd:
                    name: zm
                    executes:
                      actions: []
                """));
        assertTrue(manager.getBuiltCommand(command).isEmpty());
        assertInstanceOf(fr.maxlego08.menu.command.commands.CommandMenu.class, plugin.getCommandDispatchManager().getCommand(plugin, "zm"));
    }

    @Test
    public void aCommandNamedLikeTheAliasOfAnotherIsRefused() {
        ZCommandManager manager = (ZCommandManager) plugin.getCommandManager();
        RegisteredCommand shop = manager.register(plugin, definition("""
                commands:
                  cmd:
                    name: aliasshop
                    aliases: [aliasstore]
                    executes:
                      actions: []
                """));
        RegisteredCommand store = manager.register(plugin, definition("""
                commands:
                  cmd:
                    name: aliasstore
                    executes:
                      actions: []
                """));
        try {
            assertTrue(manager.getBuiltCommand(store).isEmpty());
            BaseCommand<ZMenuPlugin> built = manager.getBuiltCommand(shop).orElseThrow();
            assertTrue(plugin.getCommandDispatchManager().isRegistered(built));
        } finally {
            manager.unregister(shop);
            manager.unregister(store);
        }
    }
}
