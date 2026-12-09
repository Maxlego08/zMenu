package fr.maxlego08.menu.pattern;

import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.reload.ReloadContext;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.loader.ActionPatternLoader;
import fr.maxlego08.menu.loader.PatternLoader;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.requirement.checker.InventoryRequirementType;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Keeps the patterns and action patterns in {@link Registries#PATTERN} and {@link Registries#ACTION_PATTERN}. Each
 * registry is filled by a provider reading zMenu's folder, then adding the patterns registered from code or loaded from
 * a file outside the folder, so a reload keeps them.
 */
public class ZPatternManager implements PatternManager {

    @FunctionalInterface
    private interface FileParser<T> {
        @Nullable
        T parse(@NotNull File file) throws InventoryException;
    }

    private final ZMenuPlugin plugin;
    private final Map<Key, Pattern> codePatterns = new ConcurrentHashMap<>();
    private final Map<Key, ActionPattern> codeActionPatterns = new ConcurrentHashMap<>();
    private final ZRegistryManager registries;
    private final Map<File, Set<String>> waitingPatterns = new ConcurrentHashMap<>();
    private final Map<Key, File> patternFiles = new ConcurrentHashMap<>();

    /**
     * @param plugin the plugin, whose inventory manager (and so the registries) is already built
     */
    public ZPatternManager(ZMenuPlugin plugin) {
        this.plugin = plugin;
        this.registries = plugin.getInventoryManager().getRegistries();
        this.registries.provider(Registries.PATTERN, ZMenuKeys.NAMESPACE,
                context -> {
                    this.waitingPatterns.clear();
                    this.provide(context, "patterns", this::parsePattern, this.codePatterns,
                            pattern -> context.onPublish(() -> this.patternLoaded(pattern)));
                });
        this.registries.provider(Registries.ACTION_PATTERN, ZMenuKeys.NAMESPACE,
                context -> this.provide(context, "actions_patterns", this::parseActionPattern, this.codeActionPatterns, pattern -> {
                }));
        this.registries.listen(Registries.SETTINGS, new RegistryListener<>() {
            @Override
            public void onRegister(@NotNull Key key, @NotNull Settings value, @NotNull String owner) {
                ZPatternManager.this.settingsRegistered(MenuSettingsSupport.prefix(value));
            }
        });
    }

    /**
     * Loads the patterns that waited for the settings of a plugin, now registered.
     */
    private void settingsRegistered(String prefix) {
        for (Map.Entry<File, Set<String>> entry : List.copyOf(this.waitingPatterns.entrySet())) {
            entry.getValue().remove(prefix);
            if (!entry.getValue().isEmpty()) continue;
            this.waitingPatterns.remove(entry.getKey());
            try {
                this.loadPattern(entry.getKey());
            } catch (InventoryException exception) {
                Logger.info(entry.getKey().getPath() + " cannot be loaded: " + exception.getMessage(), Logger.LogType.ERROR);
            }
        }
    }

    /**
     * Takes out the patterns of files that change settings of a plugin whose settings are removed: they wait for the
     * plugin again, so that its settings, registered anew, apply to them.
     *
     * @param removed the settings removed
     * @return the names of the patterns taken out
     */
    public @NotNull Set<String> unloadPatternsUsing(@NotNull Settings removed) {
        String prefix = MenuSettingsSupport.prefix(removed);
        Set<String> names = new HashSet<>();
        for (Pattern pattern : this.getPatterns()) {
            File file = this.patternFiles.get(pattern.key());
            if (file == null || !MenuSettingsSupport.uses(pattern.settings(), removed)) continue;
            this.codePatterns.remove(pattern.key());
            this.remove(Registries.PATTERN, pattern.key());
            this.waitingPatterns.computeIfAbsent(file, ignored -> ConcurrentHashMap.newKeySet()).add(prefix);
            names.add(pattern.name());
        }
        return names;
    }

    private ZRegistryManager registries() {
        return this.registries;
    }

    private <T extends Keyed> void provide(ReloadContext<T> context, String folderName, FileParser<T> parser, Map<Key, T> fromCode,
                                           Consumer<T> loaded) {
        File folder = new File(this.plugin.getDataFolder(), folderName);
        if (!folder.exists() && !folder.mkdir()) {
            context.warn("Could not create the " + folderName + " folder");
        }
        KeyedRegistry<T> next = context.registries().registry(this.typeOf(folderName));
        for (File file : this.files(folder)) {
            try {
                T value = parser.parse(file);
                if (value == null) continue;
                if (next.contains(value.key())) {
                    context.warn(value.key(), file.getPath() + " has the same name as another pattern, it is not loaded");
                    continue;
                }
                context.register(value);
                loaded.accept(value);
                if (Configuration.enableInformationMessage) {
                    context.onPublish(() -> Logger.info(file.getPath() + " loaded successfully !", Logger.LogType.INFO));
                }
            } catch (Exception exception) {
                context.warn(file.getPath() + " cannot be loaded: " + exception.getMessage());
            }
        }
        for (T value : fromCode.values()) {
            if (next.contains(value.key())) {
                context.warn(value.key(), "a pattern registered from code has the same name as a file of " + folderName + ", the file is kept");
                continue;
            }
            context.register(value);
            loaded.accept(value);
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends Keyed> RegistryType<T> typeOf(String folderName) {
        return (RegistryType<T>) (folderName.equals("patterns") ? Registries.PATTERN : Registries.ACTION_PATTERN);
    }

    private List<File> files(File folder) {
        if (!folder.isDirectory()) return List.of();
        try (Stream<Path> stream = Files.walk(folder.toPath())) {
            return stream.skip(1).map(Path::toFile).filter(File::isFile).filter(file -> file.getName().endsWith(".yml")).sorted().toList();
        } catch (IOException exception) {
            Logger.error(exception);
            return List.of();
        }
    }

    private void patternLoaded(Pattern pattern) {
        this.plugin.getInventoryManager().loadElement(InventoryRequirementType.PATTERN, pattern.name());
    }

    /**
     * Reads a pattern file, or keeps it aside until the plugins whose section is in its {@code settings} registered
     * their settings.
     */
    @Nullable
    private Pattern parsePattern(@NotNull File file) throws InventoryException {
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection settings = configuration.getConfigurationSection(MenuSettings.SECTION);
        List<String> missing = settings == null ? List.of() : MenuSettingsSupport.missingPlugins(settings, this.plugin.getSettingsService());
        if (!missing.isEmpty()) {
            this.waitingPatterns.put(file, ConcurrentHashMap.newKeySet());
            this.waitingPatterns.get(file).addAll(missing);
            Logger.info(file.getPath() + " waits for the settings of " + String.join(", ", missing), Logger.LogType.WARNING);
            return null;
        }
        this.waitingPatterns.remove(file);
        Loader<Pattern> loader = new PatternLoader(this.plugin);
        Pattern pattern = loader.load(ZLoadContext.of(this.plugin, this.plugin, file, configuration));
        if (pattern != null) this.patternFiles.put(pattern.key(), file);
        return pattern;
    }

    @Nullable
    private ActionPattern parseActionPattern(@NotNull File file) throws InventoryException {
        Loader<ActionPattern> loader = new ActionPatternLoader(this.plugin);
        return loader.load(ZLoadContext.of(this.plugin, this.plugin, file, YamlConfiguration.loadConfiguration(file)));
    }

    private boolean inFolder(File file, String folderName) {
        Path folder = new File(this.plugin.getDataFolder(), folderName).toPath().toAbsolutePath().normalize();
        return file.toPath().toAbsolutePath().normalize().startsWith(folder);
    }

    /**
     * Puts one value in the live registry, replacing the one with the same key, without reading the folder again.
     */
    private <T extends Keyed> boolean put(RegistryType<T> type, T value, @Nullable Runnable published) {
        var report = this.registries().update(type, ZMenuKeys.NAMESPACE, editor -> {
            editor.remove(value.key());
            editor.register(value);
            if (published != null) editor.onPublish(published);
        });
        ZRegistryManager.logReport(report);
        return report.applied();
    }

    private <T extends Keyed> void remove(RegistryType<T> type, Key key) {
        ZRegistryManager.logReport(this.registries().update(type, ZMenuKeys.NAMESPACE, editor -> editor.remove(key)));
    }

    private <T extends Keyed> Optional<T> find(RegistryType<T> type, String name) {
        if (name == null) return Optional.empty();
        Key key = ZMenuKeys.tryParse(name);
        return key == null ? Optional.empty() : this.registries().registry(type).get(key);
    }

    @Override
    public @NotNull Collection<Pattern> getPatterns() {
        return List.copyOf(this.registries().registry(Registries.PATTERN).values());
    }

    @Override
    public @NotNull Collection<ActionPattern> getActionPatterns() {
        return List.copyOf(this.registries().registry(Registries.ACTION_PATTERN).values());
    }

    @Override
    public @NotNull Optional<Pattern> getPattern(String name) {
        return this.find(Registries.PATTERN, name);
    }

    @Override
    public @NotNull Optional<ActionPattern> getActionPattern(String name) {
        return this.find(Registries.ACTION_PATTERN, name);
    }

    @Override
    public void registerPattern(@NotNull Pattern pattern) {
        this.codePatterns.put(pattern.key(), pattern);
        this.put(Registries.PATTERN, pattern, () -> this.patternLoaded(pattern));
    }

    @Override
    public void registerActionPattern(@NotNull ActionPattern pattern) {
        this.codeActionPatterns.put(pattern.key(), pattern);
        this.put(Registries.ACTION_PATTERN, pattern, null);
    }

    @Override
    public void unregisterPattern(@NotNull Pattern pattern) {
        this.codePatterns.remove(pattern.key());
        this.remove(Registries.PATTERN, pattern.key());
    }

    @Override
    public void unregisterActionPattern(@NotNull ActionPattern pattern) {
        this.codeActionPatterns.remove(pattern.key());
        this.remove(Registries.ACTION_PATTERN, pattern.key());
    }

    @Override
    public Pattern loadPattern(@NotNull File file) throws InventoryException {
        Pattern pattern = this.parsePattern(file);
        if (pattern == null) return null;
        if (!this.inFolder(file, "patterns")) this.codePatterns.put(pattern.key(), pattern);
        if (!this.put(Registries.PATTERN, pattern, () -> this.patternLoaded(pattern))) return null;
        if (Configuration.enableInformationMessage) {
            Logger.info(file.getPath() + " loaded successfully !", Logger.LogType.INFO);
        }
        return pattern;
    }

    @Override
    public ActionPattern loadActionPattern(@NotNull File file) throws InventoryException {
        ActionPattern pattern = this.parseActionPattern(file);
        if (pattern == null) return null;
        if (!this.inFolder(file, "actions_patterns")) this.codeActionPatterns.put(pattern.key(), pattern);
        if (!this.put(Registries.ACTION_PATTERN, pattern, null)) return null;
        if (Configuration.enableInformationMessage) {
            Logger.info(file.getPath() + " loaded successfully !", Logger.LogType.INFO);
        }
        return pattern;
    }

    @Override
    public void loadPatterns() {
        ZRegistryManager.logReport(this.registries().reload(Registries.PATTERN));
    }

    @Override
    public void loadActionsPatterns() {
        ZRegistryManager.logReport(this.registries().reload(Registries.ACTION_PATTERN));
    }
}
