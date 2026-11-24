package fr.maxlego08.menu.loader.components.variants.frog;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.frog.FrogVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Frog;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class FrogVariantLoader extends RegistryVariantLoader<Frog.Variant> {
    public FrogVariantLoader() {
        super("frog/variant", RegistryKey.FROG_VARIANT, FrogVariantComponent::new);
    }
}
