package fr.maxlego08.menu.loader.components.variants.llama;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.component.builtin.variant.llama.LlamaVariantComponent;
import fr.maxlego08.menu.loader.components.variants.base.EnumVariantLoader;
import org.bukkit.entity.Llama;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class LlamaVariantLoader extends EnumVariantLoader<Llama.Color> {
    public LlamaVariantLoader() {
        super("llama/variant", Llama.Color.class, LlamaVariantComponent::new);
    }
}
