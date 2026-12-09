package fr.maxlego08.menu.command.commands.settings;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.command.NonSpaceStringArgumentType;
import fr.robie.paperdispatch.command.CommandDispatch;
import fr.robie.paperdispatch.command.CommandResultType;
import fr.robie.paperdispatch.command.SubCommand;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * {@code /zm settings [settings] [category]}: opens the settings editor, on zMenu's settings by default. Its
 * sub-commands read and change settings from the chat or the console.
 */
public class CommandMenuSettings extends SubCommand<ZMenuPlugin> {

    public CommandMenuSettings(ZMenuPlugin plugin) {
        super(plugin, "settings", "config");
        this.setPermission(Permission.ZMENU_SETTINGS.getPermission());
        this.addSubCommand(new CommandMenuSettingsGet(plugin));
        this.addSubCommand(new CommandMenuSettingsMenu(plugin));
        this.addSubCommand(new CommandMenuSettingsSet(plugin));
        this.addSubCommand(new CommandMenuSettingsListEntry(plugin, true));
        this.addSubCommand(new CommandMenuSettingsListEntry(plugin, false));
        this.addSubCommand(new CommandMenuSettingsReset(plugin));
        this.addSubCommand(new CommandMenuSettingsReload(plugin));
        this.addSubCommand(new CommandMenuSettingsTexts(plugin));
        this.addOptionalArgument(Commands.argument("settings", new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (Settings settings : plugin.getSettingsService().all()) {
                String key = settings.key().asString();
                if (key.startsWith(remaining)) builder.suggest(key);
            }
            return builder.buildFuture();
        }));
        this.addOptionalArgument(Commands.argument("category", new NonSpaceStringArgumentType()).suggests((context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (Settings settings : plugin.getSettingsService().all()) {
                for (SettingCategory category : settings.schema().categories()) {
                    if (category.id().startsWith(remaining)) builder.suggest(category.id());
                }
            }
            return builder.buildFuture();
        }));
    }

    /**
     * @param plugin zMenu
     * @param name   {@code <plugin>:<schema>}, or a plugin name when it registered one schema, or null for zMenu's
     * @return the settings
     */
    public static Optional<Settings> find(@NotNull ZMenuPlugin plugin, @Nullable String name) {
        if (name == null) {
            return Optional.ofNullable(plugin.getZMenuSettings());
        }
        String lower = name.toLowerCase(Locale.ROOT);
        List<Settings> all = plugin.getSettingsService().all();
        Optional<Settings> exact = all.stream().filter(settings -> settings.key().asString().equals(lower)).findFirst();
        if (exact.isPresent()) {
            return exact;
        }
        List<Settings> ofPlugin = all.stream().filter(settings -> settings.key().namespace().equals(lower)).toList();
        return ofPlugin.size() == 1 ? Optional.of(ofPlugin.getFirst()) : Optional.empty();
    }

    /**
     * Opens the editor for a player, telling the sender why it cannot.
     *
     * @return whether the editor opened
     */
    public static boolean open(@NotNull ZMenuPlugin plugin, @NotNull CommandSender sender, @NotNull Player player, @NotNull Settings settings, @Nullable String categoryId) {
        if (plugin.getSettingsEditor() == null) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_NO_DIALOGS);
            return false;
        }
        if (!plugin.getClientVersionManager().supportsDialogs(player)) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_CLIENT_NO_DIALOGS, new Placeholders().withRaw("player", player.getName()).withRaw("file", settings.plugin().getName() + "/" + settings.schema().file()));
            return false;
        }
        SettingCategory category = categoryId == null ? null
                : settings.schema().categories().stream().filter(candidate -> candidate.id().equalsIgnoreCase(categoryId)).findFirst().orElse(null);
        if (!plugin.getSettingsEditor().open(player, settings, category)) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_NOT_ALLOWED, new Placeholders().withRaw("player", player.getName()).withRaw("permission", plugin.getSettingsService().permission(settings)));
            return false;
        }
        return true;
    }

    @Override
    protected @NotNull CommandResultType perform(@NotNull CommandDispatch<ZMenuPlugin> commandDispatch) {
        Player player = commandDispatch.getSenderAsPlayer();
        if (player == null) {
            MessageUtils.message(commandDispatch.getSender(), Message.SETTINGS_COMMAND_PLAYER_ONLY);
            return CommandResultType.FAILURE;
        }
        String name = commandDispatch.getOptionalArgument("settings", String.class).orElse(null);
        Optional<Settings> settings = find(this.plugin, name);
        if (settings.isEmpty()) {
            MessageUtils.message(commandDispatch.getSender(), Message.SETTINGS_COMMAND_UNKNOWN_SETTINGS, new Placeholders().withRaw("name", String.valueOf(name)).withRaw("known", ""));
            return CommandResultType.FAILURE;
        }
        String category = commandDispatch.getOptionalArgument("category", String.class).orElse(null);
        return open(this.plugin, commandDispatch.getSender(), player, settings.get(), category) ? CommandResultType.SUCCESS : CommandResultType.FAILURE;
    }
}
