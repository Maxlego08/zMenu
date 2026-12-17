package fr.maxlego08.menu.platform.v26_1.loader.variants.pig;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import fr.maxlego08.menu.platform.v26_1.component.variants.pig.PigSoundVariantComponent;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Pig;

@AutoComponentLoader
@SinceVersion("26.1")
public final class PigSoundVariantLoader extends RegistryVariantLoader<Pig.SoundVariant> {
    public PigSoundVariantLoader() {
        super("pig/sound-variant", RegistryKey.PIG_SOUND_VARIANT, PigSoundVariantComponent::new);
    }
}
