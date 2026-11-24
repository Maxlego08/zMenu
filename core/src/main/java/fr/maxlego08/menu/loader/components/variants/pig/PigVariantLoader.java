package fr.maxlego08.menu.loader.components.variants.pig;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.pig.PigVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Pig;

@AutoComponentLoader
@SinceVersion("1.21.5")
public final class PigVariantLoader extends RegistryVariantLoader<Pig.Variant> {
    public PigVariantLoader() {
        super("pig/variant", RegistryKey.PIG_VARIANT, PigVariantComponent::new);
    }
}
