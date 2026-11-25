package fr.maxlego08.menu.command.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.command.argument.CommandArgumentValue;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * {@code type: bedrock-player}: an online player playing on Bedrock (Geyser or Floodgate). It is parsed like
 * {@code player}, completes only Bedrock players, and refuses a Java player. Without Bedrock support every value is
 * refused.
 */
public final class BedrockPlayerArgumentType implements CommandArgumentType {

    private static final DynamicCommandExceptionType NOT_BEDROCK = new DynamicCommandExceptionType(name ->
            MessageComponentSerializer.message().serialize(Component.text(name + " is not a Bedrock player")));

    private final Supplier<@Nullable BedrockService> bedrockService;

    /**
     * @param bedrockService gives zMenu's Bedrock support, or {@code null} when the server has none
     */
    public BedrockPlayerArgumentType(@NotNull Supplier<@Nullable BedrockService> bedrockService) {
        this.bedrockService = bedrockService;
    }

    @Override
    public @NotNull String getType() {
        return "bedrock-player";
    }

    @Override
    public @NotNull ArgumentType<?> createArgumentType(@NotNull ConfigurationSection options) {
        return new BedrockPlayerType();
    }

    @Override
    public @NotNull CommandArgumentValue read(@NotNull CommandContext<CommandSourceStack> context, @NotNull String name) throws CommandSyntaxException {
        Player player = context.getArgument(name, PlayerSelectorArgumentResolver.class).resolve(context.getSource()).getFirst();
        if (!this.isBedrock(player)) throw NOT_BEDROCK.create(player.getName());
        return new CommandArgumentValue(player, player.getName());
    }

    private boolean isBedrock(Player player) {
        BedrockService service = this.bedrockService.get();
        return service != null && service.isBedrockPlayer(player);
    }

    /**
     * Paper's player argument, completing only Bedrock players.
     */
    private final class BedrockPlayerType implements CustomArgumentType.Converted<PlayerSelectorArgumentResolver, PlayerSelectorArgumentResolver> {

        @Override
        public @NotNull PlayerSelectorArgumentResolver convert(@NotNull PlayerSelectorArgumentResolver nativeType) {
            return nativeType;
        }

        @Override
        public @NotNull ArgumentType<PlayerSelectorArgumentResolver> getNativeType() {
            return ArgumentTypes.player();
        }

        @Override
        public <S> @NotNull CompletableFuture<Suggestions> listSuggestions(@NotNull CommandContext<S> context, @NotNull SuggestionsBuilder builder) {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(remaining) && BedrockPlayerArgumentType.this.isBedrock(player)) {
                    builder.suggest(player.getName());
                }
            }
            return builder.buildFuture();
        }
    }
}
