package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableDamageReduction;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableItemDamageFunction;
import fr.maxlego08.menu.api.resolvable.paper.TagKeyResolvable;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BlocksAttacks;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code blocks_attacks} data component: lets the item block attacks like a shield while used.
 */
public class BlockAttacksComponent extends ItemComponent {
    private final ResolvableFloat blockDelaySeconds;
    private final ResolvableFloat disableCooldownScale;
    private final ResolvableNamespacedKey blockSound;
    private final ResolvableNamespacedKey disableSound;
    private final TagKeyResolvable<DamageType> bypassedBy;
    private final ResolvableItemDamageFunction itemDamageFunction;
    private final List<ResolvableDamageReduction> damageReductions;

    /**
     * Creates the component. A {@code null} value keeps the vanilla default.
     *
     * @param blockDelaySeconds    the time, in seconds, the item must be used before it blocks
     * @param disableCooldownScale the multiplier of the cooldown applied when an attack disables the blocking
     * @param blockSound           the sound played when an attack is blocked
     * @param disableSound         the sound played when the blocking is disabled
     * @param bypassedBy           the damage type tag that is not blocked
     * @param itemDamageFunction   how much durability the item loses when it blocks
     * @param damageReductions     how much damage is blocked, per damage type and angle
     */
    public BlockAttacksComponent(ResolvableFloat blockDelaySeconds, ResolvableFloat disableCooldownScale, ResolvableNamespacedKey blockSound, ResolvableNamespacedKey disableSound, TagKeyResolvable<DamageType> bypassedBy, ResolvableItemDamageFunction itemDamageFunction, List<ResolvableDamageReduction> damageReductions) {
        this.blockDelaySeconds = blockDelaySeconds;
        this.disableCooldownScale = disableCooldownScale;
        this.blockSound = blockSound;
        this.disableSound = disableSound;
        this.bypassedBy = bypassedBy;
        this.itemDamageFunction = itemDamageFunction;
        this.damageReductions = damageReductions;
    }


    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        BlocksAttacks.Builder builder = BlocksAttacks.blocksAttacks();

        Resolvable.applyResolvable(context, this.blockDelaySeconds, builder::blockDelaySeconds);
        Resolvable.applyResolvable(context, this.disableCooldownScale, builder::disableCooldownScale);
        Resolvable.applyResolvable(context, this.blockSound, builder::blockSound);
        Resolvable.applyResolvable(context, this.disableSound, builder::disableSound);

        Resolvable.applyResolvable(context, this.bypassedBy, builder::bypassedBy);

        Resolvable.applyResolvable(context, this.itemDamageFunction, builder::itemDamage);

        Resolvable.applyResolvable(context, this.damageReductions, builder::damageReductions);

        itemStack.setData(DataComponentTypes.BLOCKS_ATTACKS, builder.build());
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.blockDelaySeconds != null) map.put("block-delay-seconds", this.blockDelaySeconds.serialize());
        if (this.disableCooldownScale != null) map.put("disable-cooldown-scale", this.disableCooldownScale.serialize());
        if (this.blockSound != null) map.put("block-sound", this.blockSound.serialize());
        if (this.disableSound != null) map.put("disable-sound", this.disableSound.serialize());
        if (this.bypassedBy != null) map.put("bypassed-by", this.bypassedBy.serialize());
        if (this.itemDamageFunction != null) map.put("item-damage", this.itemDamageFunction.serialize());
        if (this.damageReductions != null && !this.damageReductions.isEmpty()) map.put("damage-reductions", Resolvable.serializeList(this.damageReductions));
        return map;
    }
}
