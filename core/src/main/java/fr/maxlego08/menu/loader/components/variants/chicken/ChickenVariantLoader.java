package fr.maxlego08.menu.loader.components.variants.chicken;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.chicken.ChickenVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Chicken;

@AutoComponentLoader
@SinceVersion("1.21.5")
public final class ChickenVariantLoader extends RegistryVariantLoader<Chicken.Variant> {

    public ChickenVariantLoader() {
        super("chicken/variant", RegistryKey.CHICKEN_VARIANT, ChickenVariantComponent::new);
    }

}
