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

    @FunctionalInterface
    public interface Reader {

        @NotNull
        CommandArgumentValue read(@NotNull CommandContext<CommandSourceStack> context, @NotNull String name) throws CommandSyntaxException;
    }
}
