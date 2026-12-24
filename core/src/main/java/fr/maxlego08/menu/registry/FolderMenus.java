package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.reload.ReloadContext;
import fr.maxlego08.menu.api.registry.reload.ReloadReport;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Menus read from a folder of zMenu (dialogs, Bedrock forms) and the ones other plugins load from their own files.
 * <p>
 * zMenu's are in a reloadable registry, filled by a provider reading the folder: a file that cannot be read keeps its
 * previous version, and a file in a sub folder gets a key from its path ({@code zmenu:admin/info}), so two files of the
 * same name in different folders both load. Other plugins' are kept apart, by plugin, as before.
 *
 * @param <T> the menu type
 */
public final class FolderMenus<T extends Menu> {

    /**
     * Reads one file.
     */
    @FunctionalInterface
    public interface Parser<T> {
        @Nullable
        T parse(@NotNull File file) throws Exception;
    }

    private final Plugin owner;
    private final ZRegistryManager registries;
    private final RegistryType<T> type;
    private final String folderName;
    private final Parser<T> parser;
    private final BiConsumer<T, Key> keySetter;
    private final Map<String, List<T>> others = new ConcurrentHashMap<>();

    /**
     * @param owner      zMenu
     * @param registries the registries
     * @param type       the reloadable registry of zMenu's menus
     * @param folderName the folder of zMenu's data folder they are read from
     * @param parser     reads a file of the folder
     * @param keySetter  gives a menu its path key
     * @param loaded     runs for each menu once the snapshot holding it is live
     */
    public FolderMenus(@NotNull Plugin owner, @NotNull ZRegistryManager registries, @NotNull RegistryType<T> type, @NotNull String folderName,
                       @NotNull Parser<T> parser, @NotNull BiConsumer<T, Key> keySetter, @NotNull Consumer<T> loaded) {
        this.owner = owner;
        this.registries = registries;
        this.type = type;
        this.folderName = folderName;
        this.parser = parser;
        this.keySetter = keySetter;
        registries.provider(type, ZMenuKeys.NAMESPACE, context -> this.provide(context, loaded));
    }

    private File folder() {
        return new File(this.owner.getDataFolder(), this.folderName);
    }

    private void provide(ReloadContext<T> context, Consumer<T> loaded) {
        KeyedRegistry<T> next = context.registries().registry(this.type);
        for (File file : this.files()) {
            try {
                T menu = this.parser.parse(file);
                if (menu == null) continue;
                this.applyPathKey(menu, file);
                if (next.contains(menu.key())) {
                    context.warn(menu.key(), file.getPath() + " has the same key as another file of " + this.folderName + ", it is not loaded");
                    continue;
                }
                context.register(menu);
                context.onPublish(() -> loaded.accept(menu));
                if (Configuration.enableInformationMessage) {
                    context.onPublish(() -> Logger.info(file.getPath() + " loaded successfully!"));
                }
            } catch (Exception exception) {
                Optional<T> previous = context.previous().stream().filter(menu -> file.equals(menu.getFile())).findFirst();
                if (previous.isPresent() && !next.contains(previous.get().key())) {
                    context.register(previous.get());
                    context.warn(previous.get().key(), file.getPath() + " cannot be loaded, its previous version is kept: " + exception.getMessage());
                } else {
                    context.warn(file.getPath() + " cannot be loaded: " + exception.getMessage());
                }
            }
        }
    }

    private void applyPathKey(T menu, File file) {
        String path = ZMenuKeys.inventoryPath(this.folder(), file);
        if (path != null) this.keySetter.accept(menu, ZMenuKeys.inventoryPathKey(path));
    }

    private List<File> files() {
        File folder = this.folder();
        if (!folder.exists() && !folder.mkdirs()) {
            Logger.info("Could not create the " + this.folderName + " folder", Logger.LogType.ERROR);
            return List.of();
        }
        try (Stream<Path> stream = Files.walk(folder.toPath())) {
            return stream.skip(1).map(Path::toFile).filter(File::isFile).filter(file -> file.getName().endsWith(".yml")).sorted().toList();
        } catch (IOException exception) {
            Logger.error(exception);
            return List.of();
        }
    }

    /**
     * Reads the folder again into the registry.
     *
     * @return the report, already logged
     */
    @NotNull
    public ReloadReport reload() {
        ReloadReport report = this.registries.reload(this.type);
        ZRegistryManager.logReport(report);
        return report;
    }

    /**
     * Adds a menu: one of zMenu replaces the entry with the same key in the registry, one of another plugin replaces
     * the menu of that plugin with the same key or file, so loading it again does not keep the old one.
     *
     * @return whether it was added
     */
    public boolean add(@NotNull Plugin plugin, @NotNull T menu, @Nullable File file) {
        if (!plugin.getName().equals(this.owner.getName())) {
            List<T> menus = this.others.computeIfAbsent(plugin.getName(), name -> new CopyOnWriteArrayList<>());
            menus.removeIf(other -> other.key().equals(menu.key()) || (file != null && file.equals(other.getFile())));
            menus.add(menu);
            this.registries.otherMenusChanged();
            return true;
        }
        if (file != null) this.applyPathKey(menu, file);
        ReloadReport report = this.registries.update(this.type, ZMenuKeys.NAMESPACE, editor -> {
            editor.remove(menu.key());
            editor.register(menu);
        });
        ZRegistryManager.logReport(report);
        return report.applied();
    }

    /**
     * @return zMenu's menus
     */
    @NotNull
    public Collection<T> own() {
        return List.copyOf(this.registries.registry(this.type).values());
    }

    /**
     * @return the menus of a plugin
     */
    @NotNull
    public Collection<T> of(@NotNull Plugin plugin) {
        if (plugin.getName().equals(this.owner.getName())) return this.own();
        return List.copyOf(this.others.getOrDefault(plugin.getName(), List.of()));
    }

    /**
     * @return every menu, zMenu's first, with the name of the plugin it was loaded for
     */
    @NotNull
    public Map<String, Collection<T>> byPlugin() {
        Map<String, Collection<T>> all = new LinkedHashMap<>();
        all.put(this.owner.getName(), this.own());
        this.others.forEach((name, menus) -> all.put(name, List.copyOf(menus)));
        return all;
    }

    /**
     * @return every menu
     */
    @NotNull
    public Collection<T> all() {
        List<T> all = new ArrayList<>(this.own());
        this.others.values().forEach(all::addAll);
        return all;
    }

    /**
     * Removes the menus of a plugin matching a test.
     */
    public void removeIf(@NotNull Plugin plugin, @NotNull Predicate<T> test) {
        if (!plugin.getName().equals(this.owner.getName())) {
            List<T> menus = this.others.get(plugin.getName());
            if (menus != null && menus.removeIf(test)) this.registries.otherMenusChanged();
            return;
        }
        ZRegistryManager.logReport(this.registries.update(this.type, ZMenuKeys.NAMESPACE,
                editor -> editor.previous().stream().filter(test).map(Menu::key).toList().forEach(editor::remove)));
    }

    /**
     * Removes the menus of every plugin matching a test.
     */
    public void removeEverywhereIf(@NotNull Predicate<T> test) {
        this.removeIf(this.owner, test);
        this.others.values().forEach(menus -> menus.removeIf(test));
        this.registries.otherMenusChanged();
    }

    /**
     * Removes every menu of a plugin.
     */
    public void removeAll(@NotNull Plugin plugin) {
        this.removeIf(plugin, menu -> true);
        if (this.others.remove(plugin.getName()) != null) this.registries.otherMenusChanged();
    }
}
