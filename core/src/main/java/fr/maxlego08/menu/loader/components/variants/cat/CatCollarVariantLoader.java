package fr.maxlego08.menu.loader.components.variants.cat;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.cat.CatCollarComponent;
import fr.maxlego08.menu.loader.components.variants.base.DyeColorLoader;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class CatCollarVariantLoader extends DyeColorLoader {
    public CatCollarVariantLoader() {
        super("cat/collar", CatCollarComponent::new);
    }
}
