package fr.maxlego08.menu.loader.components.variants.cow;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.cow.CowVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Cow;

@AutoComponentLoader
@SinceVersion("1.21.5")
public final class CowVariantLoader extends RegistryVariantLoader<Cow.Variant> {
    public CowVariantLoader() {
        super("cow/variant", RegistryKey.COW_VARIANT, CowVariantComponent::new);
    }
}
