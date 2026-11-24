package fr.maxlego08.menu.loader.components.variants.tropicalfish;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.tropicalfish.TropicalFishPatternColorComponent;
import fr.maxlego08.menu.loader.components.variants.base.DyeColorLoader;

@AutoComponentLoader
@SinceVersion("1.21.5")
public final class TropicalFishPatternColorComponentLoader extends DyeColorLoader {

    public TropicalFishPatternColorComponentLoader() {
        super("tropical-fish/pattern-color", TropicalFishPatternColorComponent::new);
    }
}
