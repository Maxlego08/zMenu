package fr.maxlego08.menu.command.yaml;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fr.maxlego08.menu.api.command.CommandArgument;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Brigadier arguments of the YAML commands and their completions.
 * <p>
 * An argument reads one space-separated word of any characters, like the Bukkit arguments it replaces; the last
 * argument of a command reads the rest of the line, as the extra words used to be appended to it. Completions keep
 * the old rules: the {@code auto-completion} values containing what was typed (ignoring case), or the names of the
 * online players starting with it when none matches.
 */
public final class YamlArgumentSuggestions {

    private YamlArgumentSuggestions() {
    }

    /**
     * Creates the Brigadier argument for a YAML argument.
     *
     * @param argument the argument
     * @param last     whether it is the last argument of its command, which takes the rest of the line
     * @return the argument builder
     */
    public static RequiredArgumentBuilder<CommandSourceStack, String> argument(@NotNull CommandArgument argument, boolean last) {
        RequiredArgumentBuilder<CommandSourceStack, String> builder = last
                ? Commands.argument(argument.getArgument(), StringArgumentType.greedyString())
                : Commands.argument(argument.getArgument(), new NonSpaceStringArgumentType());
        return builder.suggests((context, suggestionsBuilder) -> suggest(argument, context, suggestionsBuilder));
    }

    /**
     * Suggests the completions of an argument.
     *
     * @param argument the argument
     * @param context  the Brigadier context
     * @param builder  the builder positioned at the start of the argument
     * @return the suggestions
     */
    public static CompletableFuture<Suggestions> suggest(@NotNull CommandArgument argument, @NotNull CommandContext<CommandSourceStack> context, @NotNull SuggestionsBuilder builder) {
        CommandSender sender = context.getSource().getSender();
        String remaining = builder.getRemaining();
        int space = remaining.lastIndexOf(' ');
        if (space >= 0) {
            SuggestionsBuilder offset = builder.createOffset(builder.getStart() + space + 1);
            completions(List.of(), offset.getRemaining(), sender).forEach(offset::suggest);
            return offset.buildFuture();
        }
        completions(argument.getAutoCompletion(), remaining, sender).forEach(builder::suggest);
        return builder.buildFuture();
    }

    /**
     * The completions for what was typed: the values containing it (ignoring case), or the names of the online
     * players the sender can see that start with it when no value matches.
     *
     * @param values the {@code auto-completion} values
     * @param typed  what was typed
     * @param sender the sender
     * @return the completions
     */
    public static List<String> completions(@NotNull List<String> values, @NotNull String typed, @NotNull CommandSender sender) {
        String lower = typed.toLowerCase(Locale.ROOT);
        List<String> completions = new ArrayList<>();
        for (String value : values) {
            if (lower.isEmpty() || value.toLowerCase(Locale.ROOT).contains(lower)) completions.add(value);
        }
        if (!completions.isEmpty()) return completions;

        Player senderPlayer = sender instanceof Player player ? player : null;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if ((senderPlayer == null || senderPlayer.canSee(player)) && player.getName().toLowerCase(Locale.ROOT).startsWith(lower)) {
                completions.add(player.getName());
            }
        }
        return completions;
    }
}
