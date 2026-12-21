package fr.maxlego08.menu.loader.components.variants.axolotl;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.axolotl.AxolotlVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Axolotl;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class AxolotlVariantLoader extends EnumVariantLoader<Axolotl.Variant> {
    public AxolotlVariantLoader() {
        super("axolotl/variant", Axolotl.Variant.class, AxolotlVariantComponent::new);
    }
}
