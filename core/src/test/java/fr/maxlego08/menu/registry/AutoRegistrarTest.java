package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.registry.AutoRegistration;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.RuleLoader;
import fr.maxlego08.menu.common.utils.version.VersionFilter;
import fr.maxlego08.menu.dialog.canvas.CanvasTestSupport;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoRegistrarTest {

    private static final String PREFIX = AutoRegistrarTest.class.getName();

    public static class AddonAction extends ActionLoader {

        public AddonAction() {
            super("addon_action");
        }

        @Override
        public @Nullable Action load(@NotNull String path, @NotNull TypedMapAccessor accessor, @NotNull File file) {
            return null;
        }
    }

    public static class ClashingAction extends ActionLoader {

        public ClashingAction() {
            super("addon_action");
        }

        @Override
        public @Nullable Action load(@NotNull String path, @NotNull TypedMapAccessor accessor, @NotNull File file) {
            return null;
        }
    }

    public static class AddonRule implements RuleLoader {

        private final MenuPlugin plugin;

        public AddonRule(MenuPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public @NotNull String getType() {
            return "addon_rule";
        }

        @Override
        public @Nullable Rule load(@NotNull Map<String, Object> configuration) {
            return null;
        }
    }

    public static class AddonHook {
    }

    private static <T extends Plugin> T plugin(Class<T> type, String name) {
        Object proxy = Proxy.newProxyInstance(AutoRegistrarTest.class.getClassLoader(), new Class<?>[]{type}, (self, method, args) -> switch (method.getName()) {
            case "getName" -> name;
            case "equals" -> self == args[0];
            case "hashCode" -> System.identityHashCode(self);
            case "toString" -> name;
            default -> null;
        });
        return type.cast(proxy);
    }

    private static URLClassLoader addonLoader(Path root) throws IOException {
        Path index = root.resolve(VersionFilter.INDEX);
        Files.createDirectories(index.getParent());
        Files.writeString(index, String.join("\n",
                AutoActionLoader.class.getName() + "=" + PREFIX + "$AddonAction",
                AutoActionLoader.class.getName() + "=" + PREFIX + "$ClashingAction",
                AutoRuleLoader.class.getName() + "=" + PREFIX + "$AddonRule",
                AutoHook.class.getName() + "=" + PREFIX + "$AddonHook") + "\n");
        return new URLClassLoader(new URL[]{root.toUri().toURL()}, AutoRegistrarTest.class.getClassLoader());
    }

    @Test
    void anAddonRegistersOnlyItsOwnIndexAndLosesItOnDisable(@TempDir Path root) throws IOException {
        CanvasTestSupport.installLogger();
        MenuPlugin zMenu = plugin(MenuPlugin.class, "zMenu");
        Plugin addon = plugin(Plugin.class, "Addon");
        ZRegistryManager registries = new ZRegistryManager();
        ClassLoader zMenuLoader = AutoRegistrarTest.class.getClassLoader();

        try (URLClassLoader classLoader = addonLoader(root)) {
            assertTrue(Collections.list(classLoader.getResources(VersionFilter.INDEX)).size() > 1, "zMenu's own index is visible from the addon");

            Map<String, Set<String>> index = VersionFilter.ownIndex(classLoader, AutoRegistrarTest.class, zMenuLoader);
            assertEquals(Set.of(PREFIX + "$AddonAction", PREFIX + "$ClashingAction"), index.get(AutoActionLoader.class.getName()));
            assertEquals(Set.of(PREFIX + "$AddonRule"), index.get(AutoRuleLoader.class.getName()));

            AutoRegistration result = new AutoRegistrar(zMenu, registries).registerAddon(addon, classLoader, index, clazz -> true);

            assertEquals(Map.of("AutoActionLoader", 1, "AutoRuleLoader", 1), result.registered());
            assertEquals(2, result.total());
            assertEquals(2, result.failures().size(), String.valueOf(result.failures()));
            assertTrue(result.failures().stream().anyMatch(failure -> failure.startsWith(PREFIX + "$ClashingAction")));
            assertTrue(result.failures().stream().anyMatch(failure -> failure.startsWith(PREFIX + "$AddonHook") && failure.contains("not supported")));
        }

        assertEquals(1, registries.registry(Registries.ACTION).size(), "zMenu's own actions are not registered by the addon");
        assertEquals("Addon", registries.registry(Registries.ACTION).owner(ZMenuKeys.parse("addon_action")).orElseThrow());
        assertSame(AddonAction.class, registries.registry(Registries.ACTION).getOrThrow(ZMenuKeys.parse("addon_action")).getClass());
        assertEquals(1, registries.registry(Registries.RULE).size());
        assertEquals("Addon", registries.registry(Registries.RULE).owner(ZMenuKeys.parse("addon_rule")).orElseThrow());
        assertSame(zMenu, ((AddonRule) registries.registry(Registries.RULE).getOrThrow(ZMenuKeys.parse("addon_rule"))).plugin);

        registries.unregisterOpen("Addon");

        assertFalse(registries.registry(Registries.ACTION).contains(ZMenuKeys.parse("addon_action")));
        assertFalse(registries.registry(Registries.RULE).contains(ZMenuKeys.parse("addon_rule")));
    }
}
