package fr.maxlego08.menu.loader.components.variants.wolf;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.wolf.WolfCollarComponent;
import fr.maxlego08.menu.loader.components.variants.base.DyeColorLoader;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class WolfCollarVariantLoader extends DyeColorLoader {
    public WolfCollarVariantLoader() {
        super("wolf/collar", WolfCollarComponent::new);
    }
}
