package fr.maxlego08.menu.hooks.packetevents.loader;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimationLoader;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.hooks.packetevents.animation.PacketTitleAnimation;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

public class PacketEventTitleAnimationLoader extends TitleAnimationLoader {

    public PacketEventTitleAnimationLoader() {
        super(ZMenuKeys.parse("packet-events"));
    }

    @Override
    public TitleAnimation load(@NotNull YamlConfiguration configuration, @NotNull String path, Object... objects) throws InventoryException {
        return new PacketTitleAnimation(super.loadSettings(configuration, path));
    }
}
