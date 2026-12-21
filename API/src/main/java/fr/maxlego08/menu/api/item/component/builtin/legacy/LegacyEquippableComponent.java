package fr.maxlego08.menu.api.item.component.builtin.legacy;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.component.builtin.EquippableComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEntityType;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEntityTypeTag;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableEquipmentSlot;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@link EquippableComponent} for servers without the Paper data component API: applied through the Bukkit
 * {@code ItemMeta} equippable component.
 */
public class LegacyEquippableComponent extends EquippableComponent {

    /**
     * Creates the component; see {@link EquippableComponent} for the meaning of each value.
     *
     * @param slot              the equipment slot the item goes in
     * @param equipSound        the sound played when the item is equipped
     * @param assetId           the equipment model asset rendered when worn
     * @param dispensable       whether a dispenser can equip the item
     * @param swappable         whether the item can be equipped by right-clicking
     * @param damageOnHurt      whether the item loses durability when the wearer is hurt
     * @param equipOnInteract   whether the item can be put on an entity by interacting with it
     * @param cameraOverlay     the texture overlaid on the screen when worn on the head
     * @param canBeSheared      whether shears can remove the item from the entity wearing it
     * @param shearingSound     the sound played when the item is sheared off
     * @param allowedEntities   the entity types that can wear the item
     * @param allowedEntityTags the entity type tag that can wear the item
     */
    public LegacyEquippableComponent(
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
        super(slot, equipSound, assetId, dispensable, swappable, damageOnHurt, equipOnInteract, cameraOverlay, canBeSheared, shearingSound, allowedEntities, allowedEntityTags);
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        EquipmentSlot resolvedEquipmentSlot = Resolvable.resolve(context, this.getSlot());
        if (resolvedEquipmentSlot == null) return;

        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) return;

        org.bukkit.inventory.meta.components.EquippableComponent equippable = itemMeta.getEquippable();
        equippable.setSlot(resolvedEquipmentSlot);
        Resolvable.applyResolvable(context, this.getEquipSound(), key -> {
            Sound sound = Registry.SOUNDS.get(key);
            if (sound != null) equippable.setEquipSound(sound);
        });
        Resolvable.applyResolvable(context, this.getAssetId(), equippable::setModel);
        Resolvable.applyResolvable(context, this.getDispensable(), equippable::setDispensable);
        Resolvable.applyResolvable(context, this.getSwappable(), equippable::setSwappable);
        Resolvable.applyResolvable(context, this.getDamageOnHurt(), equippable::setDamageOnHurt);
        Resolvable.applyResolvable(context, this.getCameraOverlay(), equippable::setCameraOverlay);

        List<EntityType> allowedEntities = Resolvable.resolveList(context, this.getAllowedEntities());
        Tag<EntityType> allowedEntityTag = Resolvable.resolve(context, this.getAllowedEntityTags());
        if (!allowedEntities.isEmpty()) {
            equippable.setAllowedEntities(allowedEntities);
        } else if (allowedEntityTag != null) {
            equippable.setAllowedEntities(allowedEntityTag);
        }
        itemMeta.setEquippable(equippable);

        itemStack.setItemMeta(itemMeta);
    }
}
