package fr.maxlego08.menu.loader.components.variants.shulker;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.shulker.ShulkerColorComponent;
import fr.maxlego08.menu.loader.components.variants.base.DyeColorLoader;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class ShulkerBoxColorVariantLoader extends DyeColorLoader {
    public ShulkerBoxColorVariantLoader() {
        super("shulker/color", ShulkerColorComponent::new);
    }
}
