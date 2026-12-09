package fr.maxlego08.menu.hooks.packetevents.loader;

import fr.maxlego08.menu.api.config.load.LoadContext;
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
    public TitleAnimation load(@NotNull LoadContext context) throws InventoryException {
        return new PacketTitleAnimation(super.loadSettings(context.configuration(), context.path()));
    }
}
