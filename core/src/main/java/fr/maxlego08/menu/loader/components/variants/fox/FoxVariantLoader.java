package fr.maxlego08.menu.loader.components.variants.fox;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.fox.FoxVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Fox;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class FoxVariantLoader extends EnumVariantLoader<Fox.Type> {
    public FoxVariantLoader() {
        super("fox/variant", Fox.Type.class, FoxVariantComponent::new);
    }
}
