package fr.maxlego08.menu.loader.components.variants.rabbit;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.rabbit.RabbitVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Rabbit;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class RabbitVariantLoader extends EnumVariantLoader<Rabbit.Type> {
    public RabbitVariantLoader() {
        super("rabbit/variant", Rabbit.Type.class, RabbitVariantComponent::new);
    }
}
