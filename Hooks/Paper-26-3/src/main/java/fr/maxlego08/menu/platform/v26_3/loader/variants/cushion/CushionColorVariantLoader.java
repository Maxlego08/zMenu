package fr.maxlego08.menu.platform.v26_3.loader.variants.cushion;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.loader.components.variants.base.DyeColorLoader;
import fr.maxlego08.menu.platform.v26_3.component.variants.cushion.CushionColorComponent;

@AutoComponentLoader
@SinceVersion("26.3")
public class CushionColorVariantLoader extends DyeColorLoader {
    public CushionColorVariantLoader() {
        super("cushion/color", CushionColorComponent::new);
    }
}
