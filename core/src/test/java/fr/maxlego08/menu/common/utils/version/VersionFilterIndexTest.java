package fr.maxlego08.menu.common.utils.version;

import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.annotation.AutoListener;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.loader.ClassRegistry;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionFilterIndexTest {

    private static final String LISTENER = AutoListener.class.getName();
    private static final String ACTION = AutoActionLoader.class.getName();
    private static final String PREFIX = VersionFilterIndexTest.class.getName();

    interface Loader {
    }

    public static class First implements Loader {
    }

    public static class Second implements Loader {
    }

    @RequiresPlugin("AMissingPlugin")
    public static class NeedsPlugin implements Loader {
    }

    public static class Action implements Loader {
    }

    public static class NotALoader {
    }

    private static Path module(Path root, String name, String... lines) throws IOException {
        Path directory = root.resolve(name);
        Path index = directory.resolve(VersionFilter.INDEX);
        Files.createDirectories(index.getParent());
        Files.writeString(index, String.join("\n", lines) + "\n");
        return directory;
    }

    private static URLClassLoader loader(Path... directories) throws IOException {
        URL[] urls = new URL[directories.length];
        for (int i = 0; i < directories.length; i++) urls[i] = directories[i].toUri().toURL();
        return new URLClassLoader(urls, VersionFilterIndexTest.class.getClassLoader());
    }

    @Test
    void readsEveryIndexFileWithoutDuplicatesAndSorted(@TempDir Path root) throws IOException {
        Path core = module(root, "core",
                LISTENER + "=" + PREFIX + "$Second",
                ACTION + "=" + PREFIX + "$Action",
                "",
                LISTENER + "=" + PREFIX + "$First");
        Path hook = module(root, "hook",
                LISTENER + "=" + PREFIX + "$First",
                LISTENER + "=other.pkg.Elsewhere");

        try (URLClassLoader classLoader = loader(core, hook)) {
            assertEquals(List.of(PREFIX + "$First", PREFIX + "$Second"), VersionFilter.indexedClasses(classLoader, LISTENER, PREFIX));
            assertEquals(List.of("other.pkg.Elsewhere"), VersionFilter.indexedClasses(classLoader, LISTENER, "other."));
            assertEquals(List.of(PREFIX + "$Action"), VersionFilter.indexedClasses(classLoader, ACTION, PREFIX));
            assertEquals(List.of(), VersionFilter.indexedClasses(classLoader, "fr.maxlego08.menu.api.annotation.AutoHook", PREFIX));
        }
    }

    @Test
    void registersNestedClassesAndAppliesTheFilter(@TempDir Path root) throws IOException {
        Path core = module(root, "core",
                LISTENER + "=" + PREFIX + "$Second",
                LISTENER + "=" + PREFIX + "$NeedsPlugin",
                LISTENER + "=" + PREFIX + "$NotALoader");
        Path hook = module(root, "hook",
                LISTENER + "=" + PREFIX + "$First",
                LISTENER + "=" + PREFIX + "$Second");

        List<Loader> registered = new ArrayList<>();
        ClassRegistry<Loader, Plugin> registry = ClassRegistry.<Loader, Plugin>of(Loader.class, registered::add).tryNoArgsConstructor();

        try (URLClassLoader classLoader = loader(core, hook)) {
            int count = VersionFilter.register(classLoader, PREFIX, null, AutoListener.class, registry, clazz -> VersionFilter.passes(clazz, name -> null));
            assertEquals(2, count);
            assertEquals(List.of(First.class, Second.class), registered.stream().map(Object::getClass).toList());
        }
    }
}
