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
import fr.maxlego08.menu.api.settings.SettingTypes;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What the {@code /zm settings} sub-commands share: finding settings, suggesting them, writing values and reporting
 * a commit. Values are escaped before they are shown, so a value is never read as MiniMessage.
 */
final class SettingsCommands {

    static final String SETTINGS = "settings";
    static final String SETTING = "setting";
    static final String VALUE = "value";

    private SettingsCommands() {
    }

    static void send(@NotNull CommandSender sender, @NotNull String miniMessage) {
        sender.sendMessage(MessageUtils.component(Message.PREFIX, new Placeholders(), sender).append(MiniMessage.miniMessage().deserialize(miniMessage)));
    }

    static String escape(@NotNull String text) {
        return MiniMessage.miniMessage().escapeTags(text);
    }

    @SuppressWarnings("unchecked")
    static <T> String format(@NotNull Setting<T> setting, @NotNull Object value) {
        return escape(setting.format((T) value).replace("\n", ", "));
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
            send(sender, "<red>No settings named " + escape(settingsName) + ". <gray>Known: " + escape(String.join(", ",
                    plugin.getSettingsService().all().stream().map(known -> known.key().asString()).toList())));
            return null;
        }
        if (settingName == null) {
            return new Target(settings.get(), null);
        }
        Optional<Setting<?>> setting = setting(settings.get(), settingName);
        if (setting.isEmpty()) {
            send(sender, "<red>" + escape(settings.get().key().asString()) + " has no setting " + escape(settingName) + ".");
            return null;
        }
        if (!plugin.getSettingsService().canView(sender, settings.get(), setting.get().category())) {
            send(sender, "<red>You may not see this setting.");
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
    static void commit(@NotNull CommandSender sender, @NotNull SettingsTransaction transaction) {
        transaction.commit(sender).whenComplete((result, error) -> {
            if (error != null) {
                send(sender, "<red>The change failed: " + escape(String.valueOf(error.getMessage())));
            } else {
                report(sender, result);
            }
        });
    }

    private static void report(CommandSender sender, SettingsCommitResult result) {
        switch (result.status()) {
            case APPLIED -> {
                for (SettingChange<?> change : result.changes()) {
                    Setting<?> setting = change.setting();
                    String effect = switch (setting.applyMode()) {
                        case LIVE -> "";
                        case RELOAD -> " <gold>(takes effect after /zm reload)";
                        case RESTART -> " <red>(takes effect after a restart)";
                    };
                    send(sender, "<green>" + escape(setting.path()) + "</green>: <red>" + format(setting, change.oldValue()) + "</red> → <green>"
                            + format(setting, change.newValue()) + "</green>" + effect);
                }
            }
            case NO_CHANGES -> send(sender, "<gray>Nothing changed: it already has this value.");
            default -> {
                send(sender, "<red>" + escape(String.valueOf(result.message())));
                result.problems().forEach((setting, problems) -> problems.forEach(problem ->
                        send(sender, "<red>" + escape(setting.path()) + ": " + escape(problem))));
            }
        }
    }

    /**
     * @param setting a setting
     * @return a short word for when a change of it takes effect, for listings
     */
    static String applyBadge(@NotNull Setting<?> setting) {
        return setting.applyMode() == ApplyMode.LIVE ? "" : setting.applyMode() == ApplyMode.RELOAD ? " <gold>[reload]" : " <red>[restart]";
    }
}
