package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.event.SettingsChangeEvent;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryManager;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.save.LanguageFiles;
import fr.maxlego08.menu.settings.editor.SettingsEditor;
import net.kyori.adventure.key.Key;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Registers settings in {@link Registries#SETTINGS} and checks who may change them.
 */
public final class ZSettingsService implements SettingsService {

    private final MenuPlugin menuPlugin;
    private final RegistryManager registries;
    private final SettingsRuntime runtime;
    private final ZSettingsTexts texts;
    private volatile boolean sensitiveInGame;
    private volatile SettingsEditor editor;

    public ZSettingsService(@NotNull MenuPlugin menuPlugin, @NotNull RegistryManager registries) {
        this(menuPlugin, registries, new ZSettingsTexts(code -> languageFile(menuPlugin, code), menuPlugin.getLogger(),
                () -> MessageUtils.text(Message.SETTINGS_EDITOR_OTHER)));
    }

    private static File languageFile(MenuPlugin menuPlugin, String code) {
        try {
            LanguageFiles.open(menuPlugin, code, LanguageFiles.SETTINGS_TEXTS, Set.of(), true);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return LanguageFiles.file(menuPlugin.getDataFolder(), code, LanguageFiles.SETTINGS_TEXTS);
    }

    /**
     * @param texts the texts, read from their file by {@link #reloadTexts()}
     */
    public ZSettingsService(@NotNull MenuPlugin menuPlugin, @NotNull RegistryManager registries, @NotNull ZSettingsTexts texts) {
        this.menuPlugin = menuPlugin;
        this.registries = registries;
        this.runtime = new PaperRuntime();
        this.texts = texts;
    }

    @Override
    public @NotNull ZSettingsTexts texts() {
        return this.texts;
    }

    /**
     * Reads {@code lang/<code>/settings-texts.yml} again and reports its keys that name no registered setting.
     */
    public void reloadTexts() {
        this.texts.load();
        this.texts.checkAll(this.all());
    }

    /**
     * @param allowed whether players with the permission may change sensitive settings
     */
    public void setSensitiveInGame(boolean allowed) {
        this.sensitiveInGame = allowed;
    }

    /**
     * @param editor the in-game editor, or null on a server without dialogs
     */
    public void setEditor(@Nullable SettingsEditor editor) {
        this.editor = editor;
    }

    @Override
    public @NotNull Settings register(@NotNull Plugin plugin, @NotNull SettingsSchema schema) {
        Key key = ZMenuKeys.fileKey(plugin.getName(), schema.id());
        if (this.registries.registry(Registries.SETTINGS).contains(key)) {
            throw new IllegalArgumentException("Settings " + key.asString() + " are already registered");
        }
        File file = new File(plugin.getDataFolder(), schema.file());
        if (!file.exists() && plugin.getResource(schema.file()) != null) {
            plugin.saveResource(schema.file(), false);
        }
        ZSettings settings = new ZSettings(key, plugin, schema, new SettingsFileStore(file, defaults(plugin, schema.file())), this.runtime);
        settings.reload();
        Settings registered = this.registries.writable(Registries.SETTINGS).register(plugin, settings);
        this.texts.check(registered);
        return registered;
    }

    private static YamlConfiguration defaults(Plugin plugin, String file) {
        InputStream stream = plugin.getResource(file);
        if (stream == null) {
            return null;
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (Exception exception) {
            plugin.getLogger().warning("Cannot read the default " + file + " of the jar: " + exception.getMessage());
            return null;
        }
    }

    @Override
    public @NotNull Optional<Settings> get(@NotNull Key key) {
        return this.registries.registry(Registries.SETTINGS).get(key);
    }

    @Override
    public @NotNull Optional<Settings> get(@NotNull Plugin plugin, @NotNull String schemaId) {
        return this.get(ZMenuKeys.fileKey(plugin.getName(), schemaId));
    }

    @Override
    public @NotNull List<Settings> all() {
        return List.copyOf(this.registries.registry(Registries.SETTINGS).values());
    }

    @Override
    public @NotNull String permission(@NotNull Settings settings) {
        return "zmenu.settings." + settings.key().namespace() + "." + settings.key().value();
    }

    private static boolean trusted(@Nullable CommandSender sender) {
        return sender == null || sender instanceof ConsoleCommandSender || sender instanceof RemoteConsoleCommandSender;
    }

    @Override
    public boolean canView(@NotNull CommandSender sender, @NotNull Settings settings, @Nullable SettingCategory category) {
        if (trusted(sender)) {
            return true;
        }
        String base = this.permission(settings);
        boolean granted = sender.hasPermission(base) || (category != null && sender.hasPermission(base + "." + category.id()));
        return granted && (category == null || category.permission() == null || sender.hasPermission(category.permission()));
    }

    @Override
    public boolean canEdit(@NotNull CommandSender sender, @NotNull Settings settings, @NotNull Setting<?> setting) {
        if (trusted(sender)) {
            return true;
        }
        if (!settings.schema().contains(setting) || !this.canView(sender, settings, setting.category())) {
            return false;
        }
        if (setting.permission() != null && !sender.hasPermission(setting.permission())) {
            return false;
        }
        return !setting.isSensitive() || (this.sensitiveInGame && sender.hasPermission(this.permission(settings) + ".sensitive"));
    }

    @Override
    public boolean openEditor(@NotNull Player player, @NotNull Settings settings, @Nullable SettingCategory category) {
        return this.openEditor(player, settings, category, player);
    }

    /**
     * @param sender who is told why the editor cannot open
     * @see #openEditor(Player, Settings, SettingCategory)
     */
    public boolean openEditor(@NotNull Player player, @NotNull Settings settings, @Nullable SettingCategory category, @NotNull CommandSender sender) {
        SettingsEditor current = this.editor;
        if (current == null) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_NO_DIALOGS);
            return false;
        }
        if (!this.menuPlugin.getClientVersionManager().supportsDialogs(player)) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_CLIENT_NO_DIALOGS, new Placeholders().withRaw("player", player.getName()).withRaw("file", settings.plugin().getName() + "/" + settings.schema().file()));
            return false;
        }
        if (!current.open(player, settings, category)) {
            MessageUtils.message(sender, Message.SETTINGS_COMMAND_NOT_ALLOWED, new Placeholders().withRaw("player", player.getName()).withRaw("permission", this.permission(settings)));
            return false;
        }
        return true;
    }

    @Override
    public boolean allowsSensitiveInGame() {
        return this.sensitiveInGame;
    }

    private final class PaperRuntime implements SettingsRuntime {

        @Override
        public void sync(@NotNull Runnable task) {
            ZSettingsService.this.menuPlugin.getScheduler().run(scheduled -> task.run());
        }

        @Override
        public void async(@NotNull Runnable task) {
            ZSettingsService.this.menuPlugin.getScheduler().runAsync(scheduled -> task.run());
        }

        @Override
        public boolean fire(@NotNull SettingsChangeEvent event) {
            event.call();
            return !event.isCancelled();
        }

        @Override
        public boolean canEdit(@Nullable CommandSender actor, @NotNull Settings settings, @NotNull Setting<?> setting) {
            return actor == null || ZSettingsService.this.canEdit(actor, settings, setting);
        }

        @Override
        public @NotNull Logger logger() {
            return ZSettingsService.this.menuPlugin.getLogger();
        }
    }
}
