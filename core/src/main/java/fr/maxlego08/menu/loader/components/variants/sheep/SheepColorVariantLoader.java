package fr.maxlego08.menu.loader.components.variants.sheep;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.sheep.SheepColorComponent;
import fr.maxlego08.menu.loader.components.variants.base.DyeColorLoader;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class SheepColorVariantLoader extends DyeColorLoader {
    public SheepColorVariantLoader() {
        super("sheep/color", SheepColorComponent::new);
    }
}
