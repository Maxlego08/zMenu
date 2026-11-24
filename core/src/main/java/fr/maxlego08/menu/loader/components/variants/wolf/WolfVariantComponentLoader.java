package fr.maxlego08.menu.loader.components.variants.wolf;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.wolf.WolfVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Wolf;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class WolfVariantComponentLoader extends RegistryVariantLoader<Wolf.Variant> {
    public WolfVariantComponentLoader() {
        super("wolf/variant", RegistryKey.WOLF_VARIANT, WolfVariantComponent::new);
    }
}
