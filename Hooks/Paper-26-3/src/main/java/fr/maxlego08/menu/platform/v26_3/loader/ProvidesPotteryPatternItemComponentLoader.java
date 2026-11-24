package fr.maxlego08.menu.platform.v26_3.loader;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.loader.components.variants.base.RegistryVariantLoader;
import fr.maxlego08.menu.platform.v26_3.component.ProvidesPotteryPatternComponent;
import io.papermc.paper.block.pot.PotPatternType;
import io.papermc.paper.registry.RegistryKey;

@AutoComponentLoader
@SinceVersion("26.3")
public final class ProvidesPotteryPatternItemComponentLoader extends RegistryVariantLoader<PotPatternType> {

    public ProvidesPotteryPatternItemComponentLoader() {
        super("provides-pottery-pattern", RegistryKey.DECORATED_POT_PATTERN, ProvidesPotteryPatternComponent::new);
    }
}
