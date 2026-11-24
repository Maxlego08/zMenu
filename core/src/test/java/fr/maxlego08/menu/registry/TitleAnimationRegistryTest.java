package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.ZTitleAnimationManager;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimationLoader;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleAnimationRegistryTest {

    private static TitleAnimationLoader loader(String name) {
        return new TitleAnimationLoader(ZMenuKeys.parse(name)) {
            @Override
            public TitleAnimation load(@NotNull YamlConfiguration configuration, @NotNull String path, Object... objects) {
                return null;
            }
        };
    }

    @Test
    void anAddonLoaderIsFoundByTheNameAMenuWrites() {
        ZRegistryManager registries = new ZRegistryManager();
        TitleAnimationLoader loader = registries.writable(Registries.TITLE_ANIMATION).register("PacketEvents", loader("packet-events"));
        KeyedRegistry<TitleAnimationLoader> registry = registries.registry(Registries.TITLE_ANIMATION);

        assertEquals(Key.key("zmenu", "packet_events"), loader.key());
        for (String written : new String[]{"packet-events", "Packet-Events", "PACKET_EVENTS", "zmenu:packet-events"}) {
            assertSame(loader, registry.get(ZMenuKeys.parse(written)).orElse(null), written);
        }
        assertTrue(registry.get(ZMenuKeys.parse("other")).isEmpty());
    }

    @Test
    void theFirstLoaderIsUsedWhenAMenuNamesNone() {
        ZRegistryManager registries = new ZRegistryManager();
        ZTitleAnimationManager manager = new ZTitleAnimationManager(registries);
        assertTrue(manager.getFirstLoader().isEmpty());

        TitleAnimationLoader first = registries.writable(Registries.TITLE_ANIMATION).register("a", loader("first"));
        registries.writable(Registries.TITLE_ANIMATION).register("b", loader("second"));
        assertSame(first, manager.getFirstLoader().orElseThrow());
    }

    @Test
    void aLoaderIsReplacedAndComesBackWhenTheAddonDisables() {
        ZRegistryManager registries = new ZRegistryManager();
        WritableRegistry<TitleAnimationLoader> registry = registries.writable(Registries.TITLE_ANIMATION);
        TitleAnimationLoader original = registry.register("PacketEvents", loader("packet-events"));
        TitleAnimationLoader replacement = loader("packet_events");

        assertThrows(RegistrationException.class, () -> registry.register("Addon", loader("packet-events")));
        assertSame(original, registry.replace("Addon", replacement));
        assertSame(replacement, registries.registry(Registries.TITLE_ANIMATION).get(ZMenuKeys.parse("packet-events")).orElseThrow());

        registries.unregisterOpen("Addon");
        assertSame(original, registries.registry(Registries.TITLE_ANIMATION).get(ZMenuKeys.parse("packet-events")).orElseThrow());
    }
}
