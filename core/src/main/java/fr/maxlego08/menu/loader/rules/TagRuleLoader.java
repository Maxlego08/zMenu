package fr.maxlego08.menu.loader.rules;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryAccess;
import fr.maxlego08.menu.api.rule.MaterialTag;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.RuleConfigHelper;
import fr.maxlego08.menu.api.rule.RuleLoader;
import fr.maxlego08.menu.rules.TagRule;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@AutoRuleLoader
public class TagRuleLoader implements RuleLoader {

    private final Supplier<RegistryAccess> registries;

    public TagRuleLoader(@NotNull MenuPlugin plugin) {
        this(() -> plugin.getInventoryManager().getRegistries());
    }

    public TagRuleLoader(@NotNull Supplier<RegistryAccess> registries) {
        this.registries = registries;
    }

    @Override
    public @NotNull String getType() {
        return "tag";
    }

    @Override
    public List<String> getAliases() {
        return List.of("material-tag", "material_tag", "tags");
    }

    @Override
    public @Nullable Rule load(@NotNull Map<String, Object> configuration) {
        List<String> tags = RuleConfigHelper.getStringList(configuration, "tags");
        KeyedRegistry<MaterialTag> registry = this.registries.get().registry(Registries.MATERIAL_TAG);

        Set<Tag<Material>> materialTags = tags.stream()
                .map(ZMenuKeys::tryParse)
                .filter(Objects::nonNull)
                .map(registry::get)
                .flatMap(Optional::stream)
                .map(MaterialTag::tag)
                .collect(Collectors.toSet());

        if (materialTags.isEmpty()) {
            return null;
        }

        return new TagRule(materialTags);
    }
}
