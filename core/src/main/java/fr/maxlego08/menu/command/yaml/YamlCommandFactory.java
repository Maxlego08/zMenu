package fr.maxlego08.menu.command.yaml;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.command.RegisteredCommand;
import fr.maxlego08.menu.api.command.node.CommandArgumentDefinition;
import fr.maxlego08.menu.api.command.node.CommandFlagDefinition;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.robie.paperdispatch.command.BaseCommand;
import fr.robie.paperdispatch.command.SubCommand;
import fr.robie.paperdispatch.flag.Flag;
import fr.robie.paperdispatch.flag.Flags;
import fr.robie.paperdispatch.suggestion.StaticSuggestions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the paper-dispatch command of a {@link RegisteredCommand}, one node per command and sub-command.
 */
public final class YamlCommandFactory {

    /**
     * The prefix of the Brigadier argument holding a flag value.
     */
    public static final String FLAG_PREFIX = "flag$";

    private final ZMenuPlugin plugin;

    public YamlCommandFactory(@NotNull ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * @param command the command
     * @return its reloadable paper-dispatch command
     * @throws IllegalArgumentException if paper-dispatch refuses the tree (an argument name starting with {@value #FLAG_PREFIX}...)
     */
    @NotNull
    public BaseCommand<ZMenuPlugin> create(@NotNull RegisteredCommand command) {
        CommandNodeDefinition root = command.definition();
        BaseCommand.BaseCommandBuilder<ZMenuPlugin> builder = BaseCommand.builder(this.plugin, root.name())
                .description(root.description())
                .reloadable(true);
        this.configure(builder, root, List.of(root.name()));
        return builder.build();
    }

    private void configure(@NotNull SubCommand.SubCommandBuilder<ZMenuPlugin> builder, @NotNull CommandNodeDefinition node, @NotNull List<String> labels) {
        builder.flagValuePrefix(FLAG_PREFIX);
        if (!node.aliases().isEmpty()) builder.alias(node.aliases().toArray(String[]::new));

        String permission = node.permission();
        if (permission != null) {
            if (node.denyMessage() == null) {
                builder.permission(permission);
            } else {
                builder.addRequirement(new MessageRequirement(source -> source.getSender().hasPermission(permission), node.denyMessage()));
            }
        }
        switch (node.sender()) {
            case PLAYER -> builder.addRequirement(new MessageRequirement(source -> source.getSender() instanceof Player,
                    MessageUtils.getMessage(Message.COMMAND_NO_CONSOLE)));
            case CONSOLE -> builder.addRequirement(new MessageRequirement(source -> !(source.getSender() instanceof Player),
                    MessageUtils.getMessage(Message.COMMAND_NO_PERMISSION)));
            case ANY -> {
            }
        }

        for (CommandArgumentDefinition argument : node.arguments()) {
            ArgumentType<?> type = argument.type().createArgumentType(argument.options());
            SuggestionProvider<CommandSourceStack> suggestions = suggestions(argument.suggestions());
            if (argument.optional()) {
                builder.addOptionalArgument(argument.name(), type, suggestions);
            } else {
                builder.addRequiredArgument(argument.name(), type, suggestions);
            }
        }
        for (CommandFlagDefinition flag : node.flags()) {
            Flag<?> built = flag.isSwitch() ? Flags.boolFlag(flag.name()) : Flags.argFlag(flag.name(), flag.type().createArgumentType(flag.options()));
            if (!flag.aliases().isEmpty()) built.alias(flag.aliases().toArray(String[]::new));
            SuggestionProvider<CommandSourceStack> flagSuggestions = suggestions(flag.suggestions());
            if (flagSuggestions != null) built.suggests(flagSuggestions);
            builder.addFlag(built);
        }

        for (CommandNodeDefinition child : node.subCommands()) {
            List<String> childLabels = new ArrayList<>(labels);
            childLabels.add(child.name());
            SubCommand.SubCommandBuilder<ZMenuPlugin> childBuilder = SubCommand.builder(this.plugin, child.name());
            this.configure(childBuilder, child, childLabels);
            builder.addSubCommand(childBuilder.build());
        }

        YamlCommandExecutor executor = new YamlCommandExecutor(this.plugin, node, labels);
        builder.executes(executor::execute);
    }

    @Nullable
    private static SuggestionProvider<CommandSourceStack> suggestions(@NotNull Map<String, String> suggestions) {
        if (suggestions.isEmpty()) return null;
        if (suggestions.values().stream().allMatch(String::isEmpty)) {
            return StaticSuggestions.of(suggestions.keySet().toArray(String[]::new));
        }
        Map<String, Component> tooltips = new LinkedHashMap<>();
        suggestions.forEach((value, tooltip) -> tooltips.put(value, MiniMessage.miniMessage().deserialize(tooltip)));
        return StaticSuggestions.of(tooltips);
    }
}
