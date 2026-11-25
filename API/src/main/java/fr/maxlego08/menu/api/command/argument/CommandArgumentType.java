package fr.maxlego08.menu.api.command.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.maxlego08.menu.api.ZMenuKeys;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * A type a command argument can have in a command file ({@code type: player}, {@code type: integer}...), registered in
 * {@link fr.maxlego08.menu.api.registry.Registries#COMMAND_ARGUMENT_TYPE}.
 * <p>
 * It builds the Brigadier {@link ArgumentType} of one argument, so the client parses, validates and completes the value,
 * then reads the parsed value back as a {@link CommandArgumentValue}: the typed object and the text used for
 * placeholders. Annotate an implementation with {@link fr.maxlego08.menu.api.annotation.AutoCommandArgumentType} to
 * register it automatically.
 */
public interface CommandArgumentType extends Keyed {

    /**
     * @return the name written as {@code type} in a command file
     */
    @NotNull
    String getType();

    /**
     * Builds the Brigadier type of one argument.
     *
     * @param options the argument's section in the command file, holding the type's own options ({@code min}, {@code max}...)
     * @return the Brigadier argument type
     * @throws IllegalArgumentException if an option is invalid; the message is shown to the server owner
     */
    @NotNull
    ArgumentType<?> createArgumentType(@NotNull ConfigurationSection options);

    /**
     * Reads the value of an argument of this type once the command is parsed.
     *
     * @param context the command context
     * @param name    the argument name
     * @return the value
     * @throws CommandSyntaxException if the value cannot be resolved for this source (no matching player...)
     */
    @NotNull
    CommandArgumentValue read(@NotNull CommandContext<CommandSourceStack> context, @NotNull String name) throws CommandSyntaxException;

    /**
     * The key of this type in {@link fr.maxlego08.menu.api.registry.Registries#COMMAND_ARGUMENT_TYPE}, read from
     * {@link #getType()} like a {@code type} written in a command file.
     *
     * @return the key
     */
    @Override
    default @NotNull Key key() {
        return ZMenuKeys.parse(this.getType());
    }
}
