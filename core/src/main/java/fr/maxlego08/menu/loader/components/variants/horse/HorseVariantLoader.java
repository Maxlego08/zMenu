package fr.maxlego08.menu.loader.components.variants.horse;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.horse.HorseVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Horse;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class HorseVariantLoader extends EnumVariantLoader<Horse.Color> {
    public HorseVariantLoader() {
        super("horse/variant", Horse.Color.class, HorseVariantComponent::new);
    }
}
