package fr.maxlego08.menu.loader.components.variants.parrot;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.parrot.ParrotVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Parrot;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class ParrotVariantLoader extends EnumVariantLoader<Parrot.Variant> {
    public ParrotVariantLoader() {
        super("parrot/variant", Parrot.Variant.class, ParrotVariantComponent::new);
    }
}
