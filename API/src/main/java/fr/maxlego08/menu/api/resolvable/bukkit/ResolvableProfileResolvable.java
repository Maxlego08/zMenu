package fr.maxlego08.menu.api.resolvable.bukkit;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableString;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableUUID;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;
import org.bukkit.profile.PlayerTextures;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * A player profile, as used by player heads and mannequins: name, UUID, properties and skin patch, each optional.
 */
public class ResolvableProfileResolvable implements Resolvable<ResolvableProfile> {

    private final @Nullable ResolvableString name;
    private final @Nullable ResolvableUUID uuid;
    private final @Nullable Collection<@NotNull ProfilePropertyEntry> properties;
    private final @Nullable ResolvableNamespacedKey texture;
    private final @Nullable ResolvableNamespacedKey cape;
    private final @Nullable ResolvableNamespacedKey elytra;
    private final @Nullable ResolvableEnum<PlayerTextures.SkinModel> model;

    /**
     * Creates a profile.
     *
     * @param name       the player name, or null
     * @param uuid       the player UUID, or null
     * @param properties the profile properties (such as {@code textures}), or null
     * @param texture    the body texture asset of the skin patch, or null
     * @param cape       the cape texture asset of the skin patch, or null
     * @param elytra     the elytra texture asset of the skin patch, or null
     * @param model      the skin model of the skin patch, or null
     */
    public ResolvableProfileResolvable(
            @Nullable ResolvableString name,
            @Nullable ResolvableUUID uuid,
            @Nullable Collection<@NotNull ProfilePropertyEntry> properties,
            @Nullable ResolvableNamespacedKey texture,
            @Nullable ResolvableNamespacedKey cape,
            @Nullable ResolvableNamespacedKey elytra,
            @Nullable ResolvableEnum<PlayerTextures.SkinModel> model
    ) {
        this.name = name;
        this.uuid = uuid;
        this.properties = properties;
        this.texture = texture;
        this.cape = cape;
        this.elytra = elytra;
        this.model = model;
    }

    /**
     * Creates a profile with only a name.
     *
     * @param name the player name
     */
    public ResolvableProfileResolvable(@NotNull ResolvableString name) {
        this(name, null, null, null, null, null, null);
    }

    @Override
    public @Nullable ResolvableProfile resolve(@NotNull BuildContext context) {
        ResolvableProfile.Builder builder = ResolvableProfile.resolvableProfile();

        Resolvable.applyResolvable(context, this.name, builder::name);

        Resolvable.applyResolvable(context, this.uuid, builder::uuid);

        if (this.properties != null) {
            List<ProfileProperty> resolved = new ArrayList<>();
            for (ProfilePropertyEntry entry : this.properties) {
                ProfileProperty prop = entry.resolve(context);
                if (prop != null) {
                    resolved.add(prop);
                }
            }
            if (!resolved.isEmpty()) {
                builder.addProperties(resolved);
            }
        }

        ResolvableProfile.SkinPatch skinPatch = this.resolveSkinPatch(context);
        if (skinPatch != null) {
            builder.skinPatch(skinPatch);
        }

        return builder.build();
    }

    /**
     * Resolves a Bukkit player profile from the name, UUID and properties; the skin patch is not used.
     *
     * @param context the build context
     * @return the profile, or null when neither the name nor the UUID resolves
     */
    public @Nullable PlayerProfile resolvePlayerProfile(@NotNull BuildContext context) {
        String resolvedName = Resolvable.resolve(context, this.name);
        UUID resolvedUuid = Resolvable.resolve(context, this.uuid);
        if (resolvedName == null && resolvedUuid == null) return null;

        PlayerProfile profile = Bukkit.createProfile(resolvedUuid, resolvedName);
        if (this.properties != null) {
            for (ProfilePropertyEntry entry : this.properties) {
                ProfileProperty prop = entry.resolve(context);
                if (prop != null) {
                    profile.setProperty(prop);
                }
            }
        }
        return profile;
    }

    private @Nullable ResolvableProfile.SkinPatch resolveSkinPatch(@NotNull BuildContext context) {

        if (this.texture == null && this.cape == null && this.elytra == null && this.model == null) {
            return null;
        }

        ResolvableProfile.SkinPatchBuilder builder = ResolvableProfile.SkinPatch.skinPatch();

        Resolvable.applyResolvable(context, this.texture, builder::body);
        Resolvable.applyResolvable(context, this.cape, builder::cape);
        Resolvable.applyResolvable(context, this.elytra, builder::elytra);
        Resolvable.applyResolvable(context, this.model, builder::model);

        return builder.build();
    }

    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.name != null) map.put("name", this.name.serialize());
        if (this.uuid != null) map.put("id", this.uuid.serialize());
        if (this.properties != null && !this.properties.isEmpty()) {
            List<Object> serializedProperties = new ArrayList<>(this.properties.size());
            for (ProfilePropertyEntry entry : this.properties) {
                serializedProperties.add(entry.serialize());
            }
            map.put("properties", serializedProperties);
        }
        if (this.texture != null) map.put("texture", this.texture.serialize());
        if (this.cape != null) map.put("cape", this.cape.serialize());
        if (this.elytra != null) map.put("elytra", this.elytra.serialize());
        if (this.model != null) map.put("model", this.model.serialize());
        return map;
    }

    /**
     * A profile property, such as {@code textures}.
     */
    public static final class ProfilePropertyEntry {
        private final @NotNull ResolvableString name;
        private final @NotNull ResolvableString value;
        private final @Nullable ResolvableString signature;

        /**
         * Creates a property.
         *
         * @param name      the property name
         * @param value     the property value, base64 for {@code textures}
         * @param signature the Mojang signature, or null
         */
        public ProfilePropertyEntry(@NotNull ResolvableString name, @NotNull ResolvableString value, @Nullable ResolvableString signature) {
            this.name = name;
            this.value = value;
            this.signature = signature;
        }

        /**
         * Resolves the property.
         *
         * @param context the build context
         * @return the property, or null when the name or the value does not resolve
         */
        public @Nullable ProfileProperty resolve(@NotNull BuildContext context) {
            String resolvedName = this.name.resolve(context);
            String resolvedValue = this.value.resolve(context);
            if (resolvedName == null || resolvedValue == null) return null;
            return new ProfileProperty(resolvedName, resolvedValue, Resolvable.resolve(context, this.signature));
        }

        /**
         * Writes the property map the profile loader reads: {@code name}, {@code value} and, when set, {@code signature}.
         *
         * @return the property map
         */
        public @NotNull Map<String, Object> serialize() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", this.name.serialize());
            map.put("value", this.value.serialize());
            if (this.signature != null) map.put("signature", this.signature.serialize());
            return map;
        }
    }
}
