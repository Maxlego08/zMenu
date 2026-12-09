package fr.maxlego08.menu.hooks.bedrock;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.hooks.bedrock.loader.BedrockInventoryTypeLoader;
import fr.maxlego08.menu.registry.TypeLoader;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * The registries of the Bedrock hook, created with its {@link ZBedrockManager}.
 */
public final class BedrockRegistries {

    /**
     * How a Bedrock form of each {@code type} is built ({@code zmenu:modal}, {@code zmenu:simple}, {@code zmenu:custom}).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistryType<TypeLoader<BedrockInventoryTypeLoader<?>>> BEDROCK_TYPE =
            (RegistryType) RegistryType.createOpen(ZMenuKeys.key("bedrock_type"), TypeLoader.class);

    private BedrockRegistries() {
    }

    /**
     * @return the loader of a form type, if one is registered
     */
    @NotNull
    public static Optional<BedrockInventoryTypeLoader<?>> bedrockType(@NotNull MenuPlugin plugin, @NotNull BedrockType type) {
        return plugin.getInventoryManager().getRegistries().registry(BEDROCK_TYPE).get(TypeLoader.key(type)).map(TypeLoader::loader);
    }
}
