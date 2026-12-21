package fr.maxlego08.menu.command.argument;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * A single word that must be one of a fixed list of values, compared without case.
 */
public final class ChoiceArgumentType implements CustomArgumentType.Converted<String, String> {

    private static final DynamicCommandExceptionType UNKNOWN_VALUE = new DynamicCommandExceptionType(value -> {
        Message message = MessageComponentSerializer.message().serialize(Component.text("Unknown value: " + value));
        return message;
    });

    private final List<String> values;

    public ChoiceArgumentType(@NotNull List<String> values) {
        if (values.isEmpty()) throw new IllegalArgumentException("a choice argument needs at least one value in 'values'");
        this.values = List.copyOf(values);
    }

    @NotNull
    public List<String> getValues() {
        return this.values;
    }

    @Override
    public @NotNull String convert(@NotNull String nativeType) throws CommandSyntaxException {
        for (String value : this.values) {
            if (value.equalsIgnoreCase(nativeType)) return value;
        }
        throw UNKNOWN_VALUE.create(nativeType);
    }

    @Override
    public @NotNull ArgumentType<String> getNativeType() {
        return StringArgumentType.word();
    }

    @Override
    public <S> @NotNull CompletableFuture<Suggestions> listSuggestions(@NotNull CommandContext<S> context, @NotNull SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String value : this.values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(remaining)) builder.suggest(value);
        }
        return builder.buildFuture();
    }
}
