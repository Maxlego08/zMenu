package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEntityType;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEntityTypeTag;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEquipmentSlot;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code equippable} data component: lets the item be worn in an equipment slot. Every value except the slot may be
 * {@code null} to keep the vanilla default.
 */
@SuppressWarnings("unused")
public class EquippableComponent extends ItemComponent {
    private final @Nullable ResolvableEquipmentSlot slot;
    private final @Nullable ResolvableNamespacedKey equipSound;
    private final @Nullable ResolvableNamespacedKey assetId;
    private final @Nullable ResolvableBoolean dispensable;
    private final @Nullable ResolvableBoolean swappable;
    private final @Nullable ResolvableBoolean damageOnHurt;
    private final @Nullable ResolvableBoolean equipOnInteract;
    private final @Nullable ResolvableNamespacedKey cameraOverlay;
    private final @Nullable ResolvableBoolean canBeSheared;
    private final @Nullable ResolvableNamespacedKey shearingSound;
    private final @Nullable List<ResolvableEntityType> allowedEntities;
    private final @Nullable ResolvableEntityTypeTag allowedEntityTags;

    /**
     * Creates the component.
     *
     * @param slot              the equipment slot the item goes in
     * @param equipSound        the sound played when the item is equipped
     * @param assetId           the equipment model asset rendered when worn
     * @param dispensable       whether a dispenser can equip the item
     * @param swappable         whether the item can be equipped by right-clicking, swapping with the worn one
     * @param damageOnHurt      whether the item loses durability when the wearer is hurt
     * @param equipOnInteract   whether the item can be put on an entity by interacting with it
     * @param cameraOverlay     the texture overlaid on the screen when worn on the head
     * @param canBeSheared      whether shears can remove the item from the entity wearing it
     * @param shearingSound     the sound played when the item is sheared off
     * @param allowedEntities   the entity types that can wear the item
     * @param allowedEntityTags the entity type tag that can wear the item
     */
    public EquippableComponent(
            @Nullable ResolvableEquipmentSlot slot,
            @Nullable ResolvableNamespacedKey equipSound,
            @Nullable ResolvableNamespacedKey assetId,
            @Nullable ResolvableBoolean dispensable,
            @Nullable ResolvableBoolean swappable,
            @Nullable ResolvableBoolean damageOnHurt,
            @Nullable ResolvableBoolean equipOnInteract,
            @Nullable ResolvableNamespacedKey cameraOverlay,
            @Nullable ResolvableBoolean canBeSheared,
            @Nullable ResolvableNamespacedKey shearingSound,
            @Nullable List<ResolvableEntityType> allowedEntities,
            @Nullable ResolvableEntityTypeTag allowedEntityTags
    ) {
        this.slot = slot;
        this.equipSound = equipSound;
        this.assetId = assetId;
        this.dispensable = dispensable;
        this.swappable = swappable;
        this.damageOnHurt = damageOnHurt;
        this.equipOnInteract = equipOnInteract;
        this.cameraOverlay = cameraOverlay;
        this.canBeSheared = canBeSheared;
        this.shearingSound = shearingSound;
        this.allowedEntities = allowedEntities;
        this.allowedEntityTags = allowedEntityTags;
    }

    /**
     * Returns the equipment slot.
     *
     * @return the slot, or {@code null}
     */
    public @Nullable ResolvableEquipmentSlot getSlot() {
        return this.slot;
    }

    /**
     * Returns the sound played when the item is equipped.
     *
     * @return the sound key, or {@code null} for the default
     */
    public @Nullable ResolvableNamespacedKey getEquipSound() {
        return this.equipSound;
    }

    /**
     * Returns the equipment model asset.
     *
     * @return the asset key, or {@code null} for none
     */
    public @Nullable ResolvableNamespacedKey getAssetId() {
        return this.assetId;
    }

    /**
     * Returns whether a dispenser can equip the item.
     *
     * @return the flag, or {@code null} for the default
     */
    public @Nullable ResolvableBoolean getDispensable() {
        return this.dispensable;
    }

    /**
     * Returns whether the item can be equipped by right-clicking.
     *
     * @return the flag, or {@code null} for the default
     */
    public @Nullable ResolvableBoolean getSwappable() {
        return this.swappable;
    }

    /**
     * Returns whether the item loses durability when the wearer is hurt.
     *
     * @return the flag, or {@code null} for the default
     */
    public @Nullable ResolvableBoolean getDamageOnHurt() {
        return this.damageOnHurt;
    }

    /**
     * Returns whether the item can be put on an entity by interacting with it.
     *
     * @return the flag, or {@code null} for the default
     */
    public @Nullable ResolvableBoolean getEquipOnInteract() {
        return this.equipOnInteract;
    }

    /**
     * Returns the screen overlay texture shown when worn on the head.
     *
     * @return the texture key, or {@code null} for none
     */
    public @Nullable ResolvableNamespacedKey getCameraOverlay() {
        return this.cameraOverlay;
    }

    /**
     * Returns whether shears can remove the item from the entity wearing it.
     *
     * @return the flag, or {@code null} for the default
     */
    public @Nullable ResolvableBoolean getCanBeSheared() {
        return this.canBeSheared;
    }

    /**
     * Returns the sound played when the item is sheared off.
     *
     * @return the sound key, or {@code null} for the default
     */
    public @Nullable ResolvableNamespacedKey getShearingSound() {
        return this.shearingSound;
    }

    /**
     * Returns the entity types that can wear the item.
     *
     * @return the entity types, or {@code null} for any
     */
    public @Nullable List<ResolvableEntityType> getAllowedEntities() {
        return this.allowedEntities;
    }

    /**
     * Returns the entity type tag that can wear the item.
     *
     * @return the tag, or {@code null} for any
     */
    public @Nullable ResolvableEntityTypeTag getAllowedEntityTags() {
        return this.allowedEntityTags;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        EquipmentSlot resolvedEquipmentSlot = Resolvable.resolve(context, this.slot);
        if (resolvedEquipmentSlot != null) {
            Equippable.Builder equippable = Equippable.equippable(resolvedEquipmentSlot);

            Resolvable.applyResolvable(context, this.equipSound, equippable::equipSound);
            Resolvable.applyResolvable(context, this.assetId, equippable::assetId);
            Resolvable.applyResolvable(context, this.dispensable, equippable::dispensable);
            Resolvable.applyResolvable(context, this.swappable, equippable::swappable);
            Resolvable.applyResolvable(context, this.damageOnHurt, equippable::damageOnHurt);
            Resolvable.applyResolvable(context, this.equipOnInteract, equippable::equipOnInteract);
            Resolvable.applyResolvable(context, this.cameraOverlay, equippable::cameraOverlay);
            Resolvable.applyResolvable(context, this.canBeSheared, equippable::canBeSheared);
            Resolvable.applyResolvable(context, this.shearingSound, equippable::shearSound);

            //TODO: rework allowedEntities and allowedEntityTags to use RegistryKeySet and RegistrySet instead of List and Tag

            itemStack.setData(DataComponentTypes.EQUIPPABLE, equippable.build());
        }
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.slot != null) map.put("slot", this.slot.serialize());
        if (this.equipSound != null) map.put("equip-sound", this.equipSound.serialize());
        if (this.assetId != null) map.put("asset-id", this.assetId.serialize());
        this.putBoolean(map, "dispensable", this.dispensable, true);
        this.putBoolean(map, "swappable", this.swappable, true);
        this.putBoolean(map, "damage-on-hurt", this.damageOnHurt, true);
        this.putBoolean(map, "equip-on-interact", this.equipOnInteract, false);
        if (this.cameraOverlay != null) map.put("camera-overlay", this.cameraOverlay.serialize());
        this.putBoolean(map, "can-be-sheared", this.canBeSheared, false);
        if (this.shearingSound != null) map.put("shearing-sound", this.shearingSound.serialize());

        List<Object> allowedEntities = new ArrayList<>();
        if (this.allowedEntities != null) {
            for (ResolvableEntityType entityType : this.allowedEntities) {
                if (entityType != null) allowedEntities.add(entityType.serialize());
            }
        }
        if (this.allowedEntityTags != null) allowedEntities.add("#" + this.allowedEntityTags.serialize());
        if (!allowedEntities.isEmpty()) map.put("allowed-entities", allowedEntities);
        return map;
    }

    private void putBoolean(@NotNull Map<String, Object> map, @NotNull String key, @Nullable ResolvableBoolean value, boolean defaultValue) {
        if (value == null) return;
        if (value.isDynamic() || !Boolean.valueOf(defaultValue).equals(value.getResolvedValue())) {
            map.put(key, value.serialize());
        }
    }
}
