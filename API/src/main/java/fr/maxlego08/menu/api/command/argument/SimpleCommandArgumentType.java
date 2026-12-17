package fr.maxlego08.menu.api.command.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * A {@link CommandArgumentType} made of a factory and a reader, built with
 * {@link CommandArgumentType#of(String, Function, Reader)}.
 */
public final class SimpleCommandArgumentType implements CommandArgumentType {

    private final String type;
    private final Function<ConfigurationSection, ArgumentType<?>> factory;
    private final Reader reader;

    /**
     * Creates a type; prefer {@link CommandArgumentType#of(String, Function, Reader)}.
     *
     * @param type    the name written as {@code type} in a command file
     * @param factory builds the Brigadier type from the argument's options
     * @param reader  reads the parsed value
     */
    public SimpleCommandArgumentType(@NotNull String type, @NotNull Function<ConfigurationSection, ArgumentType<?>> factory, @NotNull Reader reader) {
        this.type = type;
        this.factory = factory;
        this.reader = reader;
    }

    @Override
    public @NotNull String getType() {
        return this.type;
    }

    @Override
    public @NotNull ArgumentType<?> createArgumentType(@NotNull ConfigurationSection options) {
        return this.factory.apply(options);
    }

    @Override
    public @NotNull CommandArgumentValue read(@NotNull CommandContext<CommandSourceStack> context, @NotNull String name) throws CommandSyntaxException {
        return this.reader.read(context, name);
    }

    @Override
    public String toString() {
        return "CommandArgumentType[" + this.type + "]";
    }

    /**
     * Reads the value of a parsed argument, see {@link CommandArgumentType#read}.
     */
    @FunctionalInterface
    public interface Reader {

        /**
         * Reads the value of an argument once the command is parsed.
         *
         * @param context the command context
         * @param name    the argument name
         * @return the value
         * @throws CommandSyntaxException if the value cannot be resolved for this source
         */
        @NotNull
        CommandArgumentValue read(@NotNull CommandContext<CommandSourceStack> context, @NotNull String name) throws CommandSyntaxException;
    }
}
