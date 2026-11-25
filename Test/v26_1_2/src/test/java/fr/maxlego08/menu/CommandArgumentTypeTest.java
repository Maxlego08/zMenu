package fr.maxlego08.menu;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.command.argument.CommandArgumentValue;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.command.argument.CommandArgumentTypes;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The built-in {@link CommandArgumentType}s: registered under their name, building a Brigadier type from their options and
 * reading the parsed value back. MockBukkit does not implement Paper's {@code ArgumentTypes}, so only the Brigadier-native
 * types are parsed here.
 */
public class CommandArgumentTypeTest {

    private static ServerMock server;
    private static ZMenuPlugin plugin;

    @BeforeAll
    public static void init() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
    }

    @AfterAll
    public static void tearDown() {
        MockBukkit.unmock();
    }

    private static KeyedRegistry<CommandArgumentType> registry() {
        return plugin.getInventoryManager().getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE);
    }

    private static CommandArgumentType type(String name) {
        return registry().getOrThrow(ZMenuKeys.parse(name));
    }

    private static ConfigurationSection options(Map<String, Object> values) {
        MemoryConfiguration section = new MemoryConfiguration();
        values.forEach(section::set);
        return section;
    }

    private static CommandSourceStack source(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(CommandArgumentTypeTest.class.getClassLoader(), new Class<?>[]{CommandSourceStack.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSender", "getExecutor" -> sender;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher(CommandArgumentType type, ConfigurationSection options, CommandArgumentValue[] result) {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal("t")
                .then(RequiredArgumentBuilder.<CommandSourceStack, Object>argument("v", (com.mojang.brigadier.arguments.ArgumentType<Object>) type.createArgumentType(options))
                        .executes(context -> {
                            result[0] = type.read(context, "v");
                            return 1;
                        })));
        return dispatcher;
    }

    private static CommandArgumentValue parse(String typeName, Map<String, Object> options, String input) throws CommandSyntaxException {
        CommandArgumentValue[] result = new CommandArgumentValue[1];
        dispatcher(type(typeName), options(options), result).execute("t " + input, source(server.getConsoleSender()));
        return result[0];
    }

    @Test
    public void everyBuiltinIsRegistered() {
        for (CommandArgumentType type : CommandArgumentTypes.builtins()) {
            assertTrue(registry().contains(ZMenuKeys.parse(type.getType())), type.getType());
        }
    }

    @Test
    public void bedrockPlayerIsRegistered() {
        assertEquals("bedrock-player", type("bedrock-player").getType());
    }

    @ParameterizedTest
    @CsvSource({
            "word, hello, hello",
            "string, '\"two words\"', two words",
            "greedy, the rest of it, the rest of it",
            "message, the rest of it, the rest of it",
            "integer, 42, 42",
            "long, 9000000000, 9000000000",
            "double, 1.5, 1.5",
            "float, 2.5, 2.5",
            "bool, true, true"
    })
    public void parsesAndReadsText(String type, String input, String expected) throws CommandSyntaxException {
        assertEquals(expected, parse(type, Map.of(), input).text());
    }

    @Test
    public void integerKeepsItsTypedValue() throws CommandSyntaxException {
        assertEquals(42, parse("integer", Map.of(), "42").value());
    }

    @Test
    public void integerHonoursBounds() {
        assertThrows(CommandSyntaxException.class, () -> parse("integer", Map.of("min", 1, "max", 10), "11"));
        assertThrows(CommandSyntaxException.class, () -> parse("integer", Map.of("min", 1, "max", 10), "0"));
    }

    @Test
    public void wordRejectsSpaces() {
        assertThrows(CommandSyntaxException.class, () -> parse("word", Map.of(), "two words"));
    }

    @Test
    public void choiceAcceptsOnlyItsValues() throws CommandSyntaxException {
        Map<String, Object> options = Map.of("values", List.of("cheat", "chat", "skin"));
        assertEquals("chat", parse("choice", options, "CHAT").text());
        assertThrows(CommandSyntaxException.class, () -> parse("choice", options, "other"));
    }

    @Test
    public void choiceSuggestsItsValues() throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(type("choice"), options(Map.of("values", List.of("cheat", "chat", "skin"))), new CommandArgumentValue[1]);
        List<String> suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse("t ch", source(server.getConsoleSender()))).get()
                .getList().stream().map(Suggestion::getText).sorted().toList();
        assertEquals(List.of("chat", "cheat"), suggestions);
    }

    @Test
    public void choiceNeedsValues() {
        assertThrows(IllegalArgumentException.class, () -> type("choice").createArgumentType(options(Map.of())));
    }

    @Test
    public void resourceNeedsAKnownRegistry() {
        assertThrows(IllegalArgumentException.class, () -> type("resource").createArgumentType(options(Map.of())));
        assertThrows(IllegalArgumentException.class, () -> type("resource").createArgumentType(options(Map.of("registry", "nope"))));
    }
}
