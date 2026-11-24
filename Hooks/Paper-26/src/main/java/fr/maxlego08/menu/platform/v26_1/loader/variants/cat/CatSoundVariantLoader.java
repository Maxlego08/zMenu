package fr.maxlego08.menu.platform.v26_1.loader.variants.cat;

import fr.maxlego08.menu.api.annotations.AutoComponentLoader;
import fr.maxlego08.menu.api.annotations.SinceVersion;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import fr.maxlego08.menu.platform.v26_1.component.variants.cat.CatSoundVariantComponent;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Cat;

@AutoComponentLoader
@SinceVersion("26.1")
public final class CatSoundVariantLoader extends RegistryVariantLoader<Cat.SoundVariant> {
    public CatSoundVariantLoader() {
        super("cat/sound-variant", RegistryKey.CAT_SOUND_VARIANT, CatSoundVariantComponent::new);
    }
}
