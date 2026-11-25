package fr.maxlego08.menu.command.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.command.argument.CommandArgumentValue;
import fr.maxlego08.menu.api.command.argument.SimpleCommandArgumentType;
import fr.robie.paperdispatch.argument.OfflinePlayerArgument;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.BlockPositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.FinePositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.EntitySelectorArgumentResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.FinePosition;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Keyed;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The argument types zMenu registers in {@link fr.maxlego08.menu.api.registry.Registries#COMMAND_ARGUMENT_TYPE}.
 */
public final class CommandArgumentTypes {

    /**
     * The registries a {@code resource} argument can read, by the name written in its {@code registry} option.
     */
    public static final Map<String, RegistryKey<?>> RESOURCE_REGISTRIES = Map.of(
            "enchantment", RegistryKey.ENCHANTMENT,
            "entity-type", RegistryKey.ENTITY_TYPE,
            "effect", RegistryKey.MOB_EFFECT,
            "sound", RegistryKey.SOUND_EVENT,
            "biome", RegistryKey.BIOME,
            "item", RegistryKey.ITEM,
            "block", RegistryKey.BLOCK,
            "attribute", RegistryKey.ATTRIBUTE
    );

    private CommandArgumentTypes() {
    }

    @NotNull
    public static List<CommandArgumentType> builtins() {
        return List.of(
                text("word", options -> StringArgumentType.word()),
                text("string", options -> StringArgumentType.string()),
                text("greedy", options -> StringArgumentType.greedyString()),
                text("message", options -> StringArgumentType.greedyString()),
                new SimpleCommandArgumentType("integer",
                        options -> IntegerArgumentType.integer(options.getInt("min", Integer.MIN_VALUE), options.getInt("max", Integer.MAX_VALUE)),
                        (context, name) -> number(context.getArgument(name, Integer.class))),
                new SimpleCommandArgumentType("long",
                        options -> LongArgumentType.longArg(options.getLong("min", Long.MIN_VALUE), options.getLong("max", Long.MAX_VALUE)),
                        (context, name) -> number(context.getArgument(name, Long.class))),
                new SimpleCommandArgumentType("double",
                        options -> DoubleArgumentType.doubleArg(options.getDouble("min", -Double.MAX_VALUE), options.getDouble("max", Double.MAX_VALUE)),
                        (context, name) -> number(context.getArgument(name, Double.class))),
                new SimpleCommandArgumentType("float",
                        options -> FloatArgumentType.floatArg((float) options.getDouble("min", -Float.MAX_VALUE), (float) options.getDouble("max", Float.MAX_VALUE)),
                        (context, name) -> number(context.getArgument(name, Float.class))),
                new SimpleCommandArgumentType("bool", options -> BoolArgumentType.bool(),
                        (context, name) -> {
                            boolean value = context.getArgument(name, Boolean.class);
                            return new CommandArgumentValue(value, String.valueOf(value));
                        }),
                new SimpleCommandArgumentType("choice",
                        options -> new ChoiceArgumentType(options.getStringList("values")),
                        (context, name) -> CommandArgumentValue.of(context.getArgument(name, String.class))),
                new SimpleCommandArgumentType("player", options -> ArgumentTypes.player(),
                        (context, name) -> {
                            Player player = context.getArgument(name, PlayerSelectorArgumentResolver.class).resolve(context.getSource()).getFirst();
                            return new CommandArgumentValue(player, player.getName());
                        }),
                new SimpleCommandArgumentType("players", options -> ArgumentTypes.players(),
                        (context, name) -> {
                            List<Player> players = context.getArgument(name, PlayerSelectorArgumentResolver.class).resolve(context.getSource());
                            return new CommandArgumentValue(players, players.stream().map(Player::getName).collect(Collectors.joining(",")));
                        }),
                new SimpleCommandArgumentType("offline-player", options -> new OfflinePlayerArgument(),
                        (context, name) -> {
                            UUID uuid = context.getArgument(name, UUID.class);
                            OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
                            return new CommandArgumentValue(player, player.getName() == null ? uuid.toString() : player.getName());
                        }),
                new SimpleCommandArgumentType("entity", options -> ArgumentTypes.entity(),
                        (context, name) -> {
                            Entity entity = context.getArgument(name, EntitySelectorArgumentResolver.class).resolve(context.getSource()).getFirst();
                            return new CommandArgumentValue(entity, entity.getUniqueId().toString());
                        }),
                new SimpleCommandArgumentType("entities", options -> ArgumentTypes.entities(),
                        (context, name) -> {
                            List<Entity> entities = context.getArgument(name, EntitySelectorArgumentResolver.class).resolve(context.getSource());
                            return new CommandArgumentValue(entities, entities.stream().map(entity -> entity.getUniqueId().toString()).collect(Collectors.joining(",")));
                        }),
                new SimpleCommandArgumentType("world", options -> ArgumentTypes.world(),
                        (context, name) -> {
                            World world = context.getArgument(name, World.class);
                            return new CommandArgumentValue(world, world.getName());
                        }),
                new SimpleCommandArgumentType("location", options -> ArgumentTypes.finePosition(options.getBoolean("center-integers", false)),
                        (context, name) -> {
                            FinePosition position = context.getArgument(name, FinePositionResolver.class).resolve(context.getSource());
                            World world = context.getSource().getLocation().getWorld();
                            return new CommandArgumentValue(position.toLocation(world), position.x() + " " + position.y() + " " + position.z());
                        }),
                new SimpleCommandArgumentType("block-position", options -> ArgumentTypes.blockPosition(),
                        (context, name) -> {
                            BlockPosition position = context.getArgument(name, BlockPositionResolver.class).resolve(context.getSource());
                            World world = context.getSource().getLocation().getWorld();
                            return new CommandArgumentValue(position.toLocation(world), position.blockX() + " " + position.blockY() + " " + position.blockZ());
                        }),
                new SimpleCommandArgumentType("item", options -> ArgumentTypes.itemStack(),
                        (context, name) -> {
                            ItemStack itemStack = context.getArgument(name, ItemStack.class);
                            return new CommandArgumentValue(itemStack, itemStack.getType().getKey().asString());
                        }),
                new SimpleCommandArgumentType("resource", CommandArgumentTypes::resource,
                        (context, name) -> {
                            Object value = context.getArgument(name, Object.class);
                            return new CommandArgumentValue(value, value instanceof Keyed keyed ? keyed.key().asString() : String.valueOf(value));
                        }),
                new SimpleCommandArgumentType("component", options -> ArgumentTypes.component(),
                        (context, name) -> {
                            Component component = context.getArgument(name, Component.class);
                            return new CommandArgumentValue(component, MiniMessage.miniMessage().serialize(component));
                        }),
                new SimpleCommandArgumentType("time", options -> ArgumentTypes.time(options.getInt("min", 0)),
                        (context, name) -> number(context.getArgument(name, Integer.class))),
                new SimpleCommandArgumentType("uuid", options -> ArgumentTypes.uuid(),
                        (context, name) -> {
                            UUID uuid = context.getArgument(name, UUID.class);
                            return new CommandArgumentValue(uuid, uuid.toString());
                        })
        );
    }

    @NotNull
    private static SimpleCommandArgumentType text(@NotNull String type, @NotNull java.util.function.Function<ConfigurationSection, ArgumentType<?>> factory) {
        return new SimpleCommandArgumentType(type, factory, (context, name) -> CommandArgumentValue.of(context.getArgument(name, String.class)));
    }

    @NotNull
    private static CommandArgumentValue number(@NotNull Number number) {
        return new CommandArgumentValue(number, String.valueOf(number));
    }

    @NotNull
    private static ArgumentType<?> resource(@NotNull ConfigurationSection options) {
        String registry = options.getString("registry");
        if (registry == null) {
            throw new IllegalArgumentException("a resource argument needs a 'registry' option, one of " + RESOURCE_REGISTRIES.keySet());
        }
        RegistryKey<?> key = RESOURCE_REGISTRIES.get(registry.toLowerCase(Locale.ROOT).replace('_', '-'));
        if (key == null) {
            throw new IllegalArgumentException("unknown registry '" + registry + "', expected one of " + RESOURCE_REGISTRIES.keySet());
        }
        return ArgumentTypes.resource(key);
    }
}
