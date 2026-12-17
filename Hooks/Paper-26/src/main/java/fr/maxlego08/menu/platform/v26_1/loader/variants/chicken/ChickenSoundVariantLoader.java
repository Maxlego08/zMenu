package fr.maxlego08.menu.platform.v26_1.loader.variants.chicken;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import fr.maxlego08.menu.platform.v26_1.component.variants.chicken.ChickenSoundVariantComponent;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Chicken;

@AutoComponentLoader
@SinceVersion("26.1")
public final class ChickenSoundVariantLoader extends RegistryVariantLoader<Chicken.SoundVariant> {
    public ChickenSoundVariantLoader() {
        super("chicken/sound-variant", RegistryKey.CHICKEN_SOUND_VARIANT, ChickenSoundVariantComponent::new);
    }
}
