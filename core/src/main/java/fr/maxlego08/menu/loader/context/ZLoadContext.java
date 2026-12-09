package fr.maxlego08.menu.loader.context;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.config.load.ButtonDefaults;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.config.load.LoadReporter;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.registry.RegistryAccess;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * zMenu's {@link LoadContext}: an immutable view of one section of a file. Its reporter logs each problem with the file
 * and the section's path, and remembers an error for the whole file.
 */
public final class ZLoadContext implements LoadContext {

    private final MenuPlugin plugin;
    private final Plugin owner;
    private final File file;
    private final YamlConfiguration configuration;
    private final String path;
    private final @Nullable Menu menu;
    private final @Nullable ButtonDefaults defaults;
    private final AtomicBoolean errors;

    private ZLoadContext(MenuPlugin plugin, Plugin owner, File file, YamlConfiguration configuration, String path,
                         @Nullable Menu menu, @Nullable ButtonDefaults defaults, AtomicBoolean errors) {
        this.plugin = plugin;
        this.owner = owner;
        this.file = file;
        this.configuration = configuration;
        this.path = path;
        this.menu = menu;
        this.defaults = defaults;
        this.errors = errors;
    }

    /**
     * The context of the root of a file.
     */
    @NotNull
    public static ZLoadContext of(@NotNull MenuPlugin plugin, @NotNull Plugin owner, @NotNull File file, @NotNull YamlConfiguration configuration) {
        return new ZLoadContext(Objects.requireNonNull(plugin), Objects.requireNonNull(owner), Objects.requireNonNull(file),
                Objects.requireNonNull(configuration), "", null, null, new AtomicBoolean());
    }

    @Override
    public @NotNull MenuPlugin plugin() {
        return this.plugin;
    }

    @Override
    public @NotNull Plugin owner() {
        return this.owner;
    }

    @Override
    public @NotNull File file() {
        return this.file;
    }

    @Override
    public @NotNull YamlConfiguration configuration() {
        return this.configuration;
    }

    @Override
    public @NotNull String path() {
        return this.path;
    }

    @Override
    public @Nullable ConfigurationSection section() {
        if (this.path.isEmpty()) return this.configuration;
        return this.configuration.getConfigurationSection(this.path.substring(0, this.path.length() - 1));
    }

    @Override
    public @NotNull RegistryAccess registries() {
        return this.plugin.getInventoryManager().getRegistries();
    }

    @Override
    public @NotNull Optional<Menu> menu() {
        return Optional.ofNullable(this.menu);
    }

    @Override
    public @NotNull Optional<ButtonDefaults> buttonDefaults() {
        return Optional.ofNullable(this.defaults);
    }

    @Override
    public @NotNull LoadReporter report() {
        return new LoadReporter() {
            @Override
            public void warn(@NotNull String message) {
                Logger.info(ZLoadContext.this.where() + message, Logger.LogType.WARNING);
            }

            @Override
            public void error(@NotNull String message) {
                ZLoadContext.this.errors.set(true);
                Logger.info(ZLoadContext.this.where() + message, Logger.LogType.ERROR);
            }

            @Override
            public boolean hasErrors() {
                return ZLoadContext.this.errors.get();
            }
        };
    }

    private String where() {
        String section = this.path.isEmpty() ? "" : " at " + this.path.substring(0, this.path.length() - 1);
        return this.file.getPath() + section + ": ";
    }

    @Override
    public @NotNull LoadContext child(@NotNull String key) {
        return this.at(this.path + key + ".");
    }

    @Override
    public @NotNull LoadContext at(@NotNull String path) {
        String normalized = path.isEmpty() || path.endsWith(".") ? path : path + ".";
        return new ZLoadContext(this.plugin, this.owner, this.file, this.configuration, normalized, this.menu, this.defaults, this.errors);
    }

    @Override
    public @NotNull LoadContext withMenu(@Nullable Menu menu) {
        return new ZLoadContext(this.plugin, this.owner, this.file, this.configuration, this.path, menu, this.defaults, this.errors);
    }

    @Override
    public @NotNull LoadContext withButtonDefaults(@Nullable ButtonDefaults defaults) {
        return new ZLoadContext(this.plugin, this.owner, this.file, this.configuration, this.path, this.menu, defaults, this.errors);
    }
}
