package fr.maxlego08.menu.loader.components.variants.salmon;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.salmon.SalmonSizeComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Salmon;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class SalmonVariantLoader extends EnumVariantLoader<Salmon.Variant> {
    public SalmonVariantLoader() {
        super("salmon/size", Salmon.Variant.class, SalmonSizeComponent::new);
    }
}
