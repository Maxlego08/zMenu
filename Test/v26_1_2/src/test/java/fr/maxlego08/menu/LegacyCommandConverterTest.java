package fr.maxlego08.menu;

import fr.maxlego08.menu.api.command.RegisteredCommand;
import fr.maxlego08.menu.api.command.node.CommandArgumentDefinition;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.api.command.node.CommandSenderType;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.command.yaml.LegacyCommandConverter;
import fr.maxlego08.menu.command.yaml.YamlCommandLoader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Command files written before zMenu 1.2.0.0, rewritten by {@link LegacyCommandConverter} and then read by the current
 * loader.
 */
public class LegacyCommandConverterTest {

    private static final File FILE = new File("commands/legacy.yml");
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

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(text);
        return configuration;
    }

    private static CommandNodeDefinition load(YamlConfiguration configuration, String key) throws Exception {
        return new YamlCommandLoader(plugin.getInventoryManager().getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE), plugin.getButtonManager())
                .load(configuration, "commands." + key, FILE);
    }

    private static final String LEGACY = """
            commands:
              shop:
                command: Shop
                permission: shop.use
                aliases: [store]
                inventory: shop_menu
                actions-requirements:
                  requirement-0:
                    requirements:
                      - type: permission
                        permission: shop.vip
                arguments:
                  - name: category
                    is-required: false
                    auto-completion: [blocks, tools]
                    default-value: blocks
                    inventory: shop_category
                    perform-main-action: false
                    actions:
                      - type: message
                        messages: ["category"]
                sub-commands:
                  buy:
                    command: buy
                    console-can-use: true
                    arguments:
                      - name: amount
                        type: integer
                      - name: note
                    actions:
                      - type: message
                        messages: ["bought"]
              empty:
                command: empty
                arguments:
                  - "target,true,target_menu"
                  - "page,false"
            """;

    @Test
    public void convertsEveryOldKeyAndLoads() throws Exception {
        YamlConfiguration configuration = yaml(LEGACY);
        LegacyCommandConverter.Result result = LegacyCommandConverter.convert(configuration);
        assertTrue(result.converted());

        ConfigurationSection shop = configuration.getConfigurationSection("commands.shop");
        assertEquals("Shop", shop.getString("name"));
        assertEquals("player", shop.getString("sender"), "console-can-use was false by default");
        assertEquals("shop_menu", shop.getString("executes.inventory"));
        assertTrue(shop.isConfigurationSection("executes.requirements"));
        assertFalse(shop.contains("inventory"));
        assertFalse(shop.contains("command"));

        CommandNodeDefinition node = load(configuration, "shop");
        assertEquals("shop", node.name());
        assertEquals(List.of("store"), node.aliases());
        assertEquals(CommandSenderType.PLAYER, node.sender());
        assertEquals(1, node.executes().requirements().size());

        CommandArgumentDefinition category = node.arguments().getFirst();
        assertTrue(category.optional());
        assertEquals("blocks", category.defaultValue());
        assertEquals(Map.of("blocks", "", "tools", ""), category.suggestions());
        assertEquals("greedy", category.type().getType(), "an untyped last argument took the rest of the line");
        assertNotNull(category.executes());
        assertEquals("shop_category", category.executes().inventory());
        assertEquals(1, category.executes().actions().size());
        assertFalse(category.mainExecutes());

        CommandNodeDefinition buy = node.subCommands().getFirst();
        assertEquals(CommandSenderType.ANY, buy.sender());
        assertEquals("integer", buy.arguments().get(0).type().getType());
        assertEquals("greedy", buy.arguments().get(1).type().getType());
        assertNull(buy.executes().inventory());
        assertEquals(1, buy.executes().actions().size());
    }

    @Test
    public void convertsTextArguments() throws Exception {
        YamlConfiguration configuration = yaml(LEGACY);
        LegacyCommandConverter.convert(configuration);

        CommandNodeDefinition node = load(configuration, "empty");
        assertNotNull(node.executes(), "a command that did nothing gets an empty executes");
        CommandArgumentDefinition target = node.arguments().get(0);
        assertEquals("word", target.type().getType());
        assertFalse(target.optional());
        assertEquals("target_menu", target.executes().inventory());
        assertTrue(node.arguments().get(1).optional());
    }

    @Test
    public void renamesTheOldTypes() throws Exception {
        YamlConfiguration configuration = yaml("""
                commands:
                  types:
                    command: types
                    arguments:
                      - {name: a, type: online-player}
                      - {name: b, type: player}
                      - {name: c, type: BOOLEAN}
                      - {name: d, type: entity-type}
                      - {name: e, type: material}
                      - {name: f, type: block}
                      - {name: g, type: bedrock-player}
                      - {name: h, type: something-else}
                """);
        LegacyCommandConverter.Result result = LegacyCommandConverter.convert(configuration);

        List<Map<?, ?>> arguments = configuration.getMapList("commands.types.arguments");
        assertEquals(List.of("player", "offline-player", "bool", "resource", "item", "resource", "bedrock-player", "greedy"),
                arguments.stream().map(argument -> argument.get("type")).toList());
        assertEquals("entity-type", arguments.get(3).get("registry"));
        assertEquals("block", arguments.get(5).get("registry"));
        assertEquals(1, result.notes().size(), "the unknown type is reported");
    }

    @Test
    public void optionalBeforeRequiredBecomesRequired() throws Exception {
        YamlConfiguration configuration = yaml("""
                commands:
                  order:
                    command: order
                    arguments:
                      - {name: a, is-required: false}
                      - {name: b}
                """);
        LegacyCommandConverter.convert(configuration);
        CommandNodeDefinition node = load(configuration, "order");
        assertFalse(node.arguments().get(0).optional());
    }

    @Test
    public void leavesTheCurrentFormatAlone() throws Exception {
        YamlConfiguration configuration = yaml("""
                commands:
                  modern:
                    permission: a
                    executes:
                      inventory: menu
                """);
        String before = configuration.saveToString();
        assertFalse(LegacyCommandConverter.convert(configuration).converted());
        assertEquals(before, configuration.saveToString());
    }

    @Test
    public void rewritesTheFileAndKeepsTheOldOne() throws Exception {
        File folder = new File(plugin.getDataFolder(), "legacy-test");
        folder.mkdirs();
        File file = new File(folder, "old.yml");
        Files.writeString(file.toPath(), """
                commands:
                  oldcmd:
                    command: oldcmd
                    console-can-use: true
                    actions: []
                """);

        Collection<RegisteredCommand> loaded = plugin.getCommandManager().loadCommand(plugin, file);
        assertEquals(1, loaded.size());

        File backup = new File(folder, "old.yml.old");
        assertTrue(backup.exists());
        assertTrue(Files.readString(backup.toPath()).contains("console-can-use"));
        YamlConfiguration rewritten = YamlConfiguration.loadConfiguration(file);
        assertTrue(rewritten.contains("commands.oldcmd.executes"));
        assertFalse(rewritten.contains("commands.oldcmd.command"));

        loaded.forEach(plugin.getCommandManager()::unregister);
    }
}
