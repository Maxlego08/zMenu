package fr.maxlego08.menu;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.maxlego08.menu.api.command.Command;
import fr.maxlego08.menu.api.command.CommandArgument;
import fr.maxlego08.menu.command.yaml.YamlCommand;
import fr.maxlego08.menu.command.yaml.YamlCommandExecutor;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * YAML commands as Brigadier trees: the tree built from a {@link Command}, and the commands run through a Brigadier
 * dispatcher (MockBukkit does not run the Paper command tree, so the built node is dispatched directly).
 */
public class YamlCommandTest {

    private static ServerMock server;
    private static ZMenuPlugin plugin;

    private PlayerMock player;
    private PlayerMock target;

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
        this.target = server.addPlayer("Steve");
    }

    @AfterEach
    public void cleanup() {
        this.player.disconnect();
        this.target.disconnect();
    }

    private static CommandArgument argument(String type, String name, boolean required, List<String> completions, String defaultValue) {
        return new ZCommandArgument(type, name, null, required, true, List.of(), completions, defaultValue);
    }

    private static Command command(String name, String permission, String denyMessage, boolean consoleCanUse, List<CommandArgument> arguments, List<Command> subCommands) {
        return new ZCommand(plugin, name, List.of("YT" + name), consoleCanUse, permission, null, arguments, List.of(), subCommands, List.of(), denyMessage, "commands." + name + ".", null);
    }

    private static Command punish() {
        return command("yamlpunish", "test.punish", null, false, List.of(
                argument("online-player", "target", true, List.of(), null),
                argument("STRING", "reason", true, List.of("cheat", "chat", "skin", "other"), null)
        ), List.of(command("info", null, null, true, List.of(argument("integer", "page", false, List.of(), "1")), List.of())));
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

    private static CommandDispatcher<CommandSourceStack> dispatcher(Command command) {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.getRoot().addChild(new YamlCommand(plugin, command).build());
        return dispatcher;
    }

    private static List<String> messages(PlayerMock player) {
        List<String> messages = new ArrayList<>();
        String message;
        while ((message = player.nextMessage()) != null) messages.add(message);
        return messages;
    }

    @Test
    public void buildsOneOptionalNodePerArgumentWithAGreedyLast() {
        YamlCommand yamlCommand = new YamlCommand(plugin, punish());
        assertTrue(yamlCommand.isReloadable());
        assertEquals(List.of("ytyamlpunish"), List.copyOf(yamlCommand.getAliases()));

        LiteralCommandNode<CommandSourceStack> root = yamlCommand.build();
        assertEquals("yamlpunish", root.getLiteral());
        assertNotNull(root.getCommand(), "runs without arguments, to send zMenu's syntax message");

        CommandNode<CommandSourceStack> targetNode = root.getChild("target");
        assertInstanceOf(ArgumentCommandNode.class, targetNode);
        assertNotNull(targetNode.getCommand());
        assertInstanceOf(CustomArgumentType.class, ((ArgumentCommandNode<?, ?>) targetNode).getType());
        assertEquals(StringArgumentType.greedyString().getType(), nativeStringType(targetNode), "a single word is sent to the client as a greedy string, like the other zMenu arguments");

        CommandNode<CommandSourceStack> reasonNode = targetNode.getChild("reason");
        assertNotNull(reasonNode.getCommand());
        assertEquals(StringArgumentType.StringType.GREEDY_PHRASE, nativeStringType(reasonNode));

        assertNotNull(root.getChild("info"), "sub-commands are literals");
        assertNotNull(root.getChild("info").getChild("page"));
    }

    private static StringArgumentType.StringType nativeStringType(CommandNode<CommandSourceStack> node) {
        Object type = ((ArgumentCommandNode<?, ?>) node).getType();
        while (type instanceof CustomArgumentType<?, ?> custom) type = custom.getNativeType();
        return ((StringArgumentType) type).getType();
    }

    @Test
    public void permissionWithoutDenyMessageHidesTheCommand() {
        LiteralCommandNode<CommandSourceStack> root = new YamlCommand(plugin, punish()).build();
        assertFalse(root.canUse(source(this.player)));
        this.player.addAttachment(plugin, "test.punish", true);
        assertTrue(root.canUse(source(this.player)));
    }

    @Test
    public void subCommandsMatchOnlyInLowerCase() throws Exception {
        Command shop = command("yamlshop", null, null, true, List.of(),
                List.of(command("buy", null, null, true, List.of(argument("STRING", "item", true, List.of(), null)), List.of())));
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(shop);

        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("yamlshop BUY stone", source(this.player)));
        assertTrue(plugin.getCommandManager().getPlayerArgument(this.player, "item").isEmpty());

        dispatcher.execute("yamlshop buy stone", source(this.player));
        assertEquals(Optional.of("stone"), plugin.getCommandManager().getPlayerArgument(this.player, "item"));
    }

    @Test
    public void permissionWithDenyMessageSendsIt() throws Exception {
        Command command = command("yamldeny", "test.deny", "&cNo way", true, List.of(), List.of());
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(command);
        assertTrue(dispatcher.getRoot().getChild("yamldeny").canUse(source(this.player)));

        messages(this.player);
        dispatcher.execute("yamldeny", source(this.player));
        assertTrue(messages(this.player).stream().anyMatch(message -> message.contains("No way")));
    }

    @Test
    public void storesTheArgumentsTheMenusRead() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(punish());
        this.player.addAttachment(plugin, "test.punish", true);

        assertEquals(1, dispatcher.execute("yamlpunish Steve cheat on a server", source(this.player)));

        assertEquals(Optional.of("Steve"), plugin.getCommandManager().getPlayerArgument(this.player, "target"));
        assertEquals(Optional.of("cheat on a server"), plugin.getCommandManager().getPlayerArgument(this.player, "reason"), "the last argument takes the rest of the line");
    }

    @Test
    public void missingRequiredArgumentSendsTheSyntax() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(punish());
        this.player.addAttachment(plugin, "test.punish", true);
        messages(this.player);

        assertEquals(0, dispatcher.execute("yamlpunish Steve", source(this.player)));
        assertTrue(messages(this.player).stream().anyMatch(message -> message.contains("/yamlpunish <target> <reason>")));
    }

    @Test
    public void invalidArgumentSendsTheValidatorMessage() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(punish());
        this.player.addAttachment(plugin, "test.punish", true);
        messages(this.player);

        dispatcher.execute("yamlpunish Nobody cheat", source(this.player));
        assertFalse(messages(this.player).isEmpty(), "the online-player message");
        assertTrue(plugin.getCommandManager().getPlayerArgument(this.player, "target").isEmpty(), "nothing is stored when an argument is invalid");
    }

    @Test
    public void consoleIsRefusedWhenNotAllowed() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(punish());
        assertEquals(0, dispatcher.execute("yamlpunish Steve cheat", source(server.getConsoleSender())));
    }

    @Test
    public void subCommandArgumentsComeAfterItsName() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(punish());
        this.player.addAttachment(plugin, "test.punish", true);

        dispatcher.execute("yamlpunish info 3", source(this.player));
        assertEquals(Optional.of("3"), plugin.getCommandManager().getPlayerArgument(this.player, "page"));

        dispatcher.execute("yamlpunish info", source(this.player));
        assertEquals(Optional.of("1"), plugin.getCommandManager().getPlayerArgument(this.player, "page"), "the default value");
    }

    @Test
    public void suggestsTheAutoCompletionValuesThenPlayers() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(punish());
        this.player.addAttachment(plugin, "test.punish", true);

        List<String> reasons = dispatcher.getCompletionSuggestions(dispatcher.parse("yamlpunish Steve ch", source(this.player))).get()
                .getList().stream().map(Suggestion::getText).toList();
        assertEquals(List.of("chat", "cheat"), reasons);

        List<String> players = dispatcher.getCompletionSuggestions(dispatcher.parse("yamlpunish St", source(this.player))).get()
                .getList().stream().map(Suggestion::getText).toList();
        assertEquals(List.of("Steve"), players);
    }

    @Test
    public void syntaxListsRequiredArgumentsFirst() {
        assertEquals("/a b <r> [<o>]", YamlCommandExecutor.buildSyntax(List.of("a", "b"), List.of(
                argument("STRING", "o", false, List.of(), null),
                argument("STRING", "r", true, List.of(), null))));
    }

    @Test
    public void registerAndUnregisterThroughTheCommandManager() {
        ZCommandManager manager = (ZCommandManager) plugin.getCommandManager();
        Command command = command("yamlregistered", null, null, true, List.of(), List.of());

        manager.registerCommand(command);
        YamlCommand yamlCommand = manager.getRegisteredCommand(command).orElseThrow();
        assertTrue(plugin.getCommandDispatchManager().isRegistered(yamlCommand));
        assertTrue(manager.getCommand("yamlregistered").isPresent());

        manager.unregisterCommands(command);
        assertFalse(plugin.getCommandDispatchManager().isRegistered(yamlCommand));
        assertTrue(manager.getRegisteredCommand(command).isEmpty());
    }

    @Test
    public void aYamlCommandCannotReplaceZm() {
        ZCommandManager manager = (ZCommandManager) plugin.getCommandManager();
        Command command = command("zm", null, null, true, List.of(), List.of());

        manager.registerCommand(command);
        assertTrue(manager.getRegisteredCommand(command).isEmpty());
        assertInstanceOf(fr.maxlego08.menu.command.commands.CommandMenu.class, plugin.getCommandDispatchManager().getCommand(plugin, "zm"));
        manager.unregisterCommands(command);
    }
}
