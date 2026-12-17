package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableColor;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvablePotionEffect;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code potion_contents} data component: the effects of a potion, splash/lingering potion or tipped arrow.
 */
@SuppressWarnings("unused")
public class PotionContentsComponent extends ItemComponent {
    private final @Nullable ResolvableRegistryEntry<PotionType> basePotionType;
    private final @Nullable Resolvable<String> customName;
    private final @Nullable ResolvableColor color;
    private final @NotNull List<ResolvablePotionEffect> potionEffects;

    /**
     * Creates the component.
     *
     * @param basePotionType the base potion type, or {@code null} for none
     * @param customName     the custom name suffix used for the item name translation key, or {@code null} for none
     * @param color          the liquid color, or {@code null} to derive it from the effects
     * @param potionEffects  the extra effects, added to those of the base type
     */
    public PotionContentsComponent(@Nullable ResolvableRegistryEntry<PotionType> basePotionType, @Nullable Resolvable<String> customName, @Nullable ResolvableColor color, @NotNull List<ResolvablePotionEffect> potionEffects) {
        this.basePotionType = basePotionType;
        this.customName = customName;
        this.color = color;
        this.potionEffects = potionEffects;
    }

    /**
     * Returns the base potion type.
     *
     * @return the potion type, or {@code null}
     */
    public @Nullable ResolvableRegistryEntry<PotionType> getBasePotionType() {
        return this.basePotionType;
    }

    /**
     * Returns the custom name suffix.
     *
     * @return the custom name, or {@code null}
     */
    public @Nullable Resolvable<String> getCustomName() {
        return this.customName;
    }

    /**
     * Returns the liquid color.
     *
     * @return the color, or {@code null} to derive it from the effects
     */
    public @Nullable ResolvableColor getColor() {
        return this.color;
    }

    /**
     * Returns the extra effects.
     *
     * @return the effects
     */
    public @NotNull List<ResolvablePotionEffect> getPotionEffects() {
        return this.potionEffects;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.basePotionType != null) map.put("potion", this.basePotionType.serialize());
        if (this.color != null) map.put("custom-color", this.color.serialize());
        if (!this.potionEffects.isEmpty()) map.put("custom-effects", Resolvable.serializeList(this.potionEffects));
        if (this.customName != null) map.put("custom-name", this.customName.serialize());
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        PotionContents.Builder builder = PotionContents.potionContents();

        Resolvable.applyResolvable(context, this.basePotionType, builder::potion);
        Resolvable.applyResolvable(context, this.color, builder::customColor);
        Resolvable.applyResolvable(context, this.customName, builder::customName);
        Resolvable.applyResolvable(context, this.potionEffects, builder::addCustomEffects);

        itemStack.setData(DataComponentTypes.POTION_CONTENTS, builder.build());
    }
}
