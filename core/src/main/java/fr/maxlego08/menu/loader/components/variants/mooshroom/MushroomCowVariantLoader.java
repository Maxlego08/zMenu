package fr.maxlego08.menu.loader.components.variants.mooshroom;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.mooshroom.MushroomVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.MushroomCow;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class MushroomCowVariantLoader extends EnumVariantLoader<MushroomCow.Variant> {
    public MushroomCowVariantLoader() {
        super("mooshroom/variant", MushroomCow.Variant.class, MushroomVariantComponent::new);
    }
}
