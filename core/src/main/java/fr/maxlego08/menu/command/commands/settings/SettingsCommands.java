package fr.maxlego08.menu.command.commands.settings;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.ChoiceSettingType;
import fr.maxlego08.menu.api.settings.ListSettingType;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingTypes;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What the {@code /zm settings} sub-commands share: finding settings, suggesting them, writing values and reporting
 * a commit. Messages are the compiled templates of {@code messages.yml}; values from players and files are values of
 * the templates, shown as written.
 */
final class SettingsCommands {

    static final String SETTINGS = "settings";
    static final String SETTING = "setting";
    static final String VALUE = "value";

    private SettingsCommands() {
    }

    /**
     * @return the message translated, its arguments shown as written
     */
    static Component text(@NotNull ZMenuPlugin plugin, @NotNull CommandSender sender, @NotNull SettingMessage message) {
        return plugin.getSettingsService().texts().render(message, sender);
    }

    @SuppressWarnings("unchecked")
    static <T> String format(@NotNull Setting<T> setting, @NotNull Object value) {
        return setting.format((T) value).replace("\n", ", ");
    }

    /**
     * @return the argument naming settings, {@code <plugin>:<schema>}, with suggestions
     */
    static RequiredArgumentBuilder<CommandSourceStack, String> settingsArgument(@NotNull ZMenuPlugin plugin) {
        return Commands.argument(SETTINGS, new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (Settings settings : plugin.getSettingsService().all()) {
                String key = settings.key().asString();
                if (key.startsWith(remaining)) builder.suggest(key);
            }
            return builder.buildFuture();
        });
    }

    /**
     * @return the argument naming a setting of the settings given before, by id or path, with suggestions
     */
    static RequiredArgumentBuilder<CommandSourceStack, String> settingArgument(@NotNull ZMenuPlugin plugin) {
        return Commands.argument(SETTING, new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            settingsOf(plugin, context).ifPresent(settings -> settings.schema().settings().stream().map(Setting::id)
                    .filter(id -> id.startsWith(remaining)).forEach(builder::suggest));
            return builder.buildFuture();
        });
    }

    /**
     * @return the argument holding a value, the rest of the command, with the current, default and possible values
     */
    static RequiredArgumentBuilder<CommandSourceStack, String> valueArgument(@NotNull ZMenuPlugin plugin) {
        return Commands.argument(VALUE, StringArgumentType.greedyString()).suggests((context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            settingsOf(plugin, context).ifPresent(settings -> setting(settings, argument(context, SETTING)).ifPresent(setting -> {
                for (String value : suggestions(settings, setting)) {
                    if (value.toLowerCase(Locale.ROOT).startsWith(remaining)) builder.suggest(value);
                }
            }));
            return builder.buildFuture();
        });
    }

    private static <T> List<String> suggestions(Settings settings, Setting<T> setting) {
        if (setting.type() == SettingTypes.BOOLEAN) {
            return List.of("true", "false");
        }
        if (setting.type() instanceof ChoiceSettingType<T> choices) {
            return choices.choices().stream().map(setting::format).toList();
        }
        if (setting.type() instanceof ListSettingType<?> list && list.elementType() instanceof ChoiceSettingType<?> choices) {
            return choices.choices().stream().map(Object::toString).toList();
        }
        return List.of(setting.format(settings.get(setting)).replace("\n", "\\n"), setting.format(setting.defaultValue()).replace("\n", "\\n"));
    }

    private static Optional<Settings> settingsOf(ZMenuPlugin plugin, CommandContext<CommandSourceStack> context) {
        String name = argument(context, SETTINGS);
        return name == null ? Optional.empty() : CommandMenuSettings.find(plugin, name);
    }

    private static @Nullable String argument(CommandContext<CommandSourceStack> context, String name) {
        try {
            return context.getArgument(name, String.class);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * @param settings some settings
     * @param name     the id or the path of a setting
     * @return the setting
     */
    static Optional<Setting<?>> setting(@NotNull Settings settings, @Nullable String name) {
        if (name == null) {
            return Optional.empty();
        }
        Optional<Setting<?>> byId = settings.schema().setting(name);
        if (byId.isPresent()) {
            return byId;
        }
        return settings.schema().settings().stream().filter(setting -> setting.path().equalsIgnoreCase(name)).findFirst();
    }

    /**
     * Finds the settings and the setting of a command, telling the sender when one is unknown.
     */
    static @Nullable Target target(@NotNull ZMenuPlugin plugin, @NotNull CommandSender sender, @NotNull String settingsName, @Nullable String settingName) {
        Optional<Settings> settings = CommandMenuSettings.find(plugin, settingsName);
        if (settings.isEmpty()) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_UNKNOWN_SETTINGS, new Placeholders().withRaw("name", settingsName).withRaw("known", String.join(", ", plugin.getSettingsService().all().stream().map(known -> known.key().asString()).toList())));
            return null;
        }
        if (settingName == null) {
            return new Target(settings.get(), null);
        }
        Optional<Setting<?>> setting = setting(settings.get(), settingName);
        if (setting.isEmpty()) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_UNKNOWN_SETTING, new Placeholders().withRaw("settings", settings.get().key().asString()).withRaw("name", settingName));
            return null;
        }
        if (!plugin.getSettingsService().canView(sender, settings.get(), setting.get().category())) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_NOT_VISIBLE);
            return null;
        }
        return new Target(settings.get(), setting.get());
    }

    /**
     * @param settings the settings
     * @param setting  a setting of them, or null when only the settings were named
     */
    record Target(@NotNull Settings settings, @Nullable Setting<?> setting) {
    }

    /**
     * Commits a transaction for the sender and reports the outcome to them.
     */
    static void commit(@NotNull ZMenuPlugin plugin, @NotNull CommandSender sender, @NotNull SettingsTransaction transaction) {
        transaction.commit(sender).whenComplete((result, error) -> {
            if (error != null) {
                MessageUtils.message(sender, Message.SETTINGS_COMMAND_ERROR, new Placeholders().withComponent("message", text(plugin, sender, SettingMessages.message(SettingMessages.COMMIT_FAILED, "reason", String.valueOf(error.getMessage())))));
            } else {
                report(plugin, sender, result);
            }
        });
    }

    private static void report(ZMenuPlugin plugin, CommandSender sender, SettingsCommitResult result) {
        switch (result.status()) {
            case APPLIED -> {
                for (SettingChange<?> change : result.changes()) {
                    Setting<?> setting = change.setting();
                    Component effect = switch (setting.applyMode()) {
                        case LIVE -> Component.empty();
                        case RELOAD -> MessageUtils.component(Message.SETTINGS_COMMAND_AFTER_RELOAD, new Placeholders(), sender);
                        case RESTART -> MessageUtils.component(Message.SETTINGS_COMMAND_AFTER_RESTART, new Placeholders(), sender);
                    };
                    MessageUtils.message(sender, Message.SETTINGS_COMMAND_CHANGED, new Placeholders().withRaw("path", setting.path()).withRaw("old", format(setting, change.oldValue())).withRaw("new", format(setting, change.newValue())).withComponent("effect", effect));
                }
            }
            case NO_CHANGES -> MessageUtils.message(sender, Message.SETTINGS_COMMAND_NO_CHANGE);
            default -> {
                if (result.message() != null) {
                    MessageUtils.message(sender, Message.SETTINGS_COMMAND_ERROR, new Placeholders().withComponent("message", text(plugin, sender, result.message())));
                }
                result.problems().forEach((setting, problems) -> problems.forEach(problem ->
                        MessageUtils.message(sender, Message.SETTINGS_COMMAND_PROBLEM, new Placeholders().withRaw("path", setting.path()).withComponent("problem", text(plugin, sender, problem)))));
            }
        }
    }

    /**
     * @param setting a setting
     * @param sender  who reads it
     * @return a short word for when a change of it takes effect, for listings
     */
    static Component applyBadge(@NotNull Setting<?> setting, @NotNull CommandSender sender) {
        if (setting.applyMode() == ApplyMode.LIVE) {
            return Component.empty();
        }
        return MessageUtils.component(setting.applyMode() == ApplyMode.RELOAD ? Message.SETTINGS_EDITOR_RELOAD : Message.SETTINGS_EDITOR_RESTART, new Placeholders(), sender);
    }
}
