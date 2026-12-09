package fr.maxlego08.menu.common.utils.version;

import fr.maxlego08.menu.api.annotation.*;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.loader.ClassRegistry;
import fr.maxlego08.menu.api.version.MinecraftVersion;
import fr.maxlego08.menu.api.version.PluginVersion;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.annotation.Annotation;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

public class VersionFilter {

    /**
     * The index written at compile time by zMenu's annotation processor: one {@code <annotation>=<class binary name>}
     * line per class annotated with an {@code @Auto*} annotation.
     */
    public static final String INDEX = "META-INF/zmenu/auto.idx";

    static final int JAVA_21_CLASS_FILE_VERSION = 65;
    static final String JAVA_25_MINECRAFT_VERSION = "26.1";

    private static final Map<ClassLoader, Map<String, Set<String>>> INDEX_CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private VersionFilter() {
    }

    public static boolean passes(@NotNull Class<?> clazz) {
        return passes(clazz, name -> Bukkit.getPluginManager().getPlugin(name));
    }

    static boolean passes(@NotNull Class<?> clazz, @NotNull Function<String, Plugin> pluginLookup) {
        RequiresPlugin requiresPlugin = clazz.getAnnotation(RequiresPlugin.class);
        if (requiresPlugin != null) {
            Plugin plugin = pluginLookup.apply(requiresPlugin.value());

            if (plugin == null) return false;

            if (requiresPlugin.checkMode() == RequiresPlugin.CheckMode.EXISTS_AND_ENABLED && !plugin.isEnabled()) return false;

            String requiredVersionStr = requiresPlugin.version();
            if (!requiredVersionStr.isEmpty()) {
                try {
                    PluginVersion pluginVersion = PluginVersion.parse(plugin.getDescription().getVersion());
                    PluginVersion requiredVersion = PluginVersion.parse(requiredVersionStr);
                    if (!requiresPlugin.type().compare(pluginVersion.compareTo(requiredVersion))) {
                        return false;
                    }
                } catch (Throwable throwable) {
                    Logger.info("Could not compare the version of " + requiresPlugin.value() + " for " + clazz.getName() + ", skipping it: " + throwable.getMessage(), Logger.LogType.WARNING);
                    return false;
                }
            }
        }

        SinceVersion since = clazz.getAnnotation(SinceVersion.class);
        if (since != null) {
            MinecraftVersion minimum = MinecraftVersion.parse(since.value());
            if (!MinecraftVersion.getCurrentVersion().isAtLeast(minimum)) {
                return false;
            }
        }

        UntilVersion until = clazz.getAnnotation(UntilVersion.class);
        if (until != null) {
            MinecraftVersion maximum = MinecraftVersion.parse(until.value());
            if (!MinecraftVersion.getCurrentVersion().isAtMost(maximum)) {
                return false;
            }
        }

        RequireSupport requireSupport = clazz.getAnnotation(RequireSupport.class);
        if (requireSupport != null) {
            return requireSupport.value().evaluate();
        }

        return true;

    }

    /**
     * Registers every class of the compile-time index ({@value #INDEX}, every copy visible from the plugin's class
     * loader) annotated with {@code annotation} whose name starts with {@code packageName}, in class name order,
     * when it passes {@link #passes(Class)}.
     */
    public static <T, A extends Annotation, P extends Plugin> int scanAndRegister(
            @NotNull String packageName,
            @NotNull P plugin,
            @NotNull Class<A> annotation,
            @NotNull ClassRegistry<T, P> registry) {
        return register(plugin.getClass().getClassLoader(), packageName, plugin, annotation, registry, VersionFilter::passes, maxClassFileVersion());
    }

    static <T, A extends Annotation, P extends Plugin> int register(
            @NotNull ClassLoader classLoader,
            @NotNull String packageName,
            P plugin,
            @NotNull Class<A> annotation,
            @NotNull ClassRegistry<T, P> registry,
            @NotNull Predicate<Class<?>> filter) {
        return register(classLoader, packageName, plugin, annotation, registry, filter, Integer.MAX_VALUE);
    }

    static <T, A extends Annotation, P extends Plugin> int register(
            @NotNull ClassLoader classLoader,
            @NotNull String packageName,
            P plugin,
            @NotNull Class<A> annotation,
            @NotNull ClassRegistry<T, P> registry,
            @NotNull Predicate<Class<?>> filter,
            int maxClassFileVersion) {

        int count = 0;

        for (String className : indexedClasses(classLoader, annotation.getName(), packageName)) {
            try {
                int classFileVersion = classFileVersion(classLoader, className);
                if (classFileVersion > maxClassFileVersion) {
                    if (Configuration.enableDebug) Logger.info("Skipping " + className + ": its class file version " + classFileVersion + " is newer than this server reads (" + maxClassFileVersion + ")");
                    continue;
                }
                Class<?> clazz = Class.forName(className, false, classLoader);
                if (!registry.getExpectedType().isAssignableFrom(clazz)) continue;
                if (!filter.test(clazz)) continue;
                if (registry.load(plugin, clazz)) count++;
            } catch (Throwable throwable) {
                String pluginName = plugin == null ? "zMenu" : plugin.getName();
                String authors = plugin == null ? "" : String.valueOf(plugin.getDescription().getAuthors());
                Logger.error("Failed to load class " + className + " for plugin " + pluginName + " with annotation " + annotation.getSimpleName() + " due to: " + throwable + ". The rest of zMenu is unaffected, please report this to the plugin developer (" + authors + ")");
                if (Configuration.enableDebug) Logger.error(throwable);
            }
        }

        return count;
    }

    /**
     * The newest class file major version this server can load: the running Java's, and no newer than Java 21's
     * ({@value #JAVA_21_CLASS_FILE_VERSION}) before Minecraft {@value #JAVA_25_MINECRAFT_VERSION}, whose Paper reads
     * every plugin class with an ASM that does not know later class files. zMenu's Paper 26 modules are compiled
     * for Java 25 and are left out there before they are loaded.
     */
    static int maxClassFileVersion() {
        int runtime = Runtime.version().feature() + 44;
        if (MinecraftVersion.getCurrentVersion().isAtLeast(MinecraftVersion.parse(JAVA_25_MINECRAFT_VERSION))) return runtime;
        return Math.min(runtime, JAVA_21_CLASS_FILE_VERSION);
    }

    /**
     * The major version of the class file of {@code className} read from {@code classLoader} without loading the
     * class, or {@code 0} when it cannot be read, so that the class is then loaded and any error reported as before.
     */
    static int classFileVersion(@NotNull ClassLoader classLoader, @NotNull String className) {
        try (InputStream stream = classLoader.getResourceAsStream(className.replace('.', '/') + ".class")) {
            if (stream == null) return 0;
            byte[] header = stream.readNBytes(8);
            if (header.length < 8 || (header[0] & 0xFF) != 0xCA || (header[1] & 0xFF) != 0xFE || (header[2] & 0xFF) != 0xBA || (header[3] & 0xFF) != 0xBE) return 0;
            return ((header[6] & 0xFF) << 8) | (header[7] & 0xFF);
        } catch (IOException exception) {
            return 0;
        }
    }

    /**
     * The binary names of the indexed classes annotated with {@code annotationName} whose name starts with
     * {@code packageName}, without duplicates and sorted.
     */
    static List<String> indexedClasses(@NotNull ClassLoader classLoader, @NotNull String annotationName, @NotNull String packageName) {
        Set<String> classes = index(classLoader).getOrDefault(annotationName, Set.of());
        List<String> result = new ArrayList<>();
        for (String className : classes) {
            if (className.startsWith(packageName)) result.add(className);
        }
        return result;
    }

    private static Map<String, Set<String>> index(ClassLoader classLoader) {
        synchronized (INDEX_CACHE) {
            return INDEX_CACHE.computeIfAbsent(classLoader, VersionFilter::readIndex);
        }
    }

    /**
     * The index of an addon only, by annotation name: the copies of {@value #INDEX} found in the addon class loader's
     * own class path ({@link URLClassLoader#findResources(String)}, which does not ask the parent loaders, so neither
     * zMenu's index nor another plugin's is read), or else in the jar or directory the class {@code anchor} was loaded
     * from. A copy also visible from zMenu's own class loader is left out.
     *
     * @param addonLoader the class loader of the addon
     * @param anchor      a class of the addon, used when its loader is not a {@link URLClassLoader}
     * @param zMenuLoader zMenu's class loader
     */
    public static @NotNull Map<String, Set<String>> ownIndex(@NotNull ClassLoader addonLoader, @NotNull Class<?> anchor, @NotNull ClassLoader zMenuLoader) {
        List<URL> urls = new ArrayList<>();
        try {
            if (addonLoader instanceof URLClassLoader urlClassLoader) {
                urls.addAll(Collections.list(urlClassLoader.findResources(INDEX)));
            } else {
                URL location = anchor.getProtectionDomain().getCodeSource() == null ? null : anchor.getProtectionDomain().getCodeSource().getLocation();
                if (location != null) {
                    String path = location.toString();
                    urls.add(path.endsWith("/") ? URI.create(path + INDEX).toURL() : URI.create("jar:" + path + "!/" + INDEX).toURL());
                }
            }
            Set<String> zMenuIndexes = new HashSet<>();
            for (URL url : Collections.list(zMenuLoader.getResources(INDEX))) zMenuIndexes.add(url.toString());
            urls.removeIf(url -> zMenuIndexes.contains(url.toString()));
        } catch (IOException | IllegalArgumentException exception) {
            Logger.error("Could not find the " + INDEX + " of " + anchor.getName() + ": " + exception.getMessage());
        }
        return readIndex(Collections.enumeration(urls), true);
    }

    private static Map<String, Set<String>> readIndex(ClassLoader classLoader) {
        try {
            return readIndex(classLoader.getResources(INDEX), false);
        } catch (IOException exception) {
            Logger.error("Could not read " + INDEX + ": " + exception.getMessage());
            return new HashMap<>();
        }
    }

    private static Map<String, Set<String>> readIndex(Enumeration<URL> resources, boolean skipMissing) {
        Map<String, Set<String>> index = new HashMap<>();
        while (resources.hasMoreElements()) {
            URL url = resources.nextElement();
            try {
                URLConnection connection = url.openConnection();
                connection.setUseCaches(false);
                try (InputStream stream = connection.getInputStream();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        int separator = line.indexOf('=');
                        if (line.isEmpty() || line.startsWith("#") || separator <= 0) continue;
                        index.computeIfAbsent(line.substring(0, separator).trim(), k -> new TreeSet<>()).add(line.substring(separator + 1).trim());
                    }
                }
            } catch (FileNotFoundException exception) {
                if (!skipMissing) Logger.error("Could not read " + INDEX + ": " + exception.getMessage());
            } catch (IOException exception) {
                Logger.error("Could not read " + INDEX + ": " + exception.getMessage());
            }
        }
        return index;
    }

}
