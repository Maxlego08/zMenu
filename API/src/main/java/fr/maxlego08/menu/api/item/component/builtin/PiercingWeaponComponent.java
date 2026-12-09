package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PiercingWeapon;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code piercing_weapon} data component: a weapon whose attack (a jab) hits every entity along its reach.
 */
@SuppressWarnings("unused")
public class PiercingWeaponComponent extends ItemComponent {
    private final @NotNull ResolvableBoolean dealsKnockback;
    private final @NotNull ResolvableBoolean dismounts;
    private final @Nullable ResolvableNamespacedKey sound;
    private final @Nullable ResolvableNamespacedKey hitSound;

    /**
     * Creates the component.
     *
     * @param dealsKnockback whether hit entities are knocked back
     * @param dismounts      whether hit entities are dismounted
     * @param sound          the sound played on attack, or {@code null} for none
     * @param hitSound       the sound played when an entity is hit, or {@code null} for none
     */
    public PiercingWeaponComponent(@NotNull ResolvableBoolean dealsKnockback, @NotNull ResolvableBoolean dismounts, @Nullable ResolvableNamespacedKey sound, @Nullable ResolvableNamespacedKey hitSound) {
        this.dealsKnockback = dealsKnockback;
        this.dismounts = dismounts;
        this.sound = sound;
        this.hitSound = hitSound;
    }

    /**
     * Returns whether hit entities are knocked back.
     *
     * @return the flag
     */
    public @NotNull ResolvableBoolean isDealsKnockback() {
        return this.dealsKnockback;
    }

    /**
     * Returns whether hit entities are dismounted.
     *
     * @return the flag
     */
    public @NotNull ResolvableBoolean isDismounts() {
        return this.dismounts;
    }

    /**
     * Returns the sound played on attack.
     *
     * @return the sound key, or {@code null} for none
     */
    public @Nullable ResolvableNamespacedKey getSound() {
        return this.sound;
    }

    /**
     * Returns the sound played when an entity is hit.
     *
     * @return the sound key, or {@code null} for none
     */
    public @Nullable ResolvableNamespacedKey getHitSound() {
        return this.hitSound;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (!Boolean.TRUE.equals(this.dealsKnockback.serialize())) map.put("deals-knockback", this.dealsKnockback.serialize());
        if (!Boolean.FALSE.equals(this.dismounts.serialize())) map.put("dismounts", this.dismounts.serialize());
        if (this.sound != null) map.put("sound", this.sound.serialize());
        if (this.hitSound != null) map.put("hit-sound", this.hitSound.serialize());
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        PiercingWeapon.Builder builder = PiercingWeapon.piercingWeapon();

        this.applyResolvable(context, builder::dealsKnockback, this.dealsKnockback);
        this.applyResolvable(context, builder::dismounts, this.dismounts);
        this.applyResolvable(context, builder::sound, this.sound);
        this.applyResolvable(context, builder::hitSound, this.hitSound);

        itemStack.setData(DataComponentTypes.PIERCING_WEAPON, builder.build());
    }
}
