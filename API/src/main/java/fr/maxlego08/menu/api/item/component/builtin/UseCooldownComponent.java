package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Sets the {@code use_cooldown} data component: the cooldown applied after the item is used.
 */
@SuppressWarnings("unused")
public class UseCooldownComponent extends ItemComponent {
    private final ResolvableFloat cooldownSeconds;
    private final @Nullable ResolvableNamespacedKey cooldownGroup;

    /**
     * Creates the component.
     *
     * @param cooldownSeconds the cooldown, in seconds
     * @param cooldownGroup   the group sharing the cooldown, or {@code null} for the item type
     */
    public UseCooldownComponent(ResolvableFloat cooldownSeconds, @Nullable ResolvableNamespacedKey cooldownGroup) {
        this.cooldownSeconds = cooldownSeconds;
        this.cooldownGroup = cooldownGroup;
    }

    /**
     * Returns the cooldown.
     *
     * @return the cooldown, in seconds
     */
    public ResolvableFloat getCooldownSeconds() {
        return this.cooldownSeconds;
    }

    /**
     * Returns the group sharing the cooldown.
     *
     * @return the group key, or {@code null} for the item type
     */
    public @Nullable ResolvableNamespacedKey getCooldownGroup() {
        return this.cooldownGroup;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (!Objects.equals(this.cooldownSeconds.serialize(), 0f)) map.put("seconds", this.cooldownSeconds.serialize());
        if (this.cooldownGroup != null) map.put("cooldown-group", this.cooldownGroup.serialize());
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Float seconds = this.cooldownSeconds.resolve(context);
        if (seconds == null) return;

        UseCooldown.Builder useCooldown = UseCooldown.useCooldown(seconds);

        Resolvable.applyResolvable(context, this.cooldownGroup, useCooldown::cooldownGroup);

        itemStack.setData(DataComponentTypes.USE_COOLDOWN, useCooldown.build());
    }
}
