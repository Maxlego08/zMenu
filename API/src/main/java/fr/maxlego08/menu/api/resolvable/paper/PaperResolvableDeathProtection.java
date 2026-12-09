package fr.maxlego08.menu.api.resolvable.paper;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import io.papermc.paper.datacomponent.item.DeathProtection;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code death_protection} item component, which saves its holder from death like a totem of undying.
 */
public final class PaperResolvableDeathProtection implements Resolvable<DeathProtection> {
    private final List<PaperResolvableConsumeEffect> effectsResolvable;

    /**
     * Creates the component.
     *
     * @param effectsResolvable the effects applied when the item saves its holder; those that do not resolve are skipped
     */
    public PaperResolvableDeathProtection(List<PaperResolvableConsumeEffect> effectsResolvable) {
        this.effectsResolvable = effectsResolvable;
    }

    @Override
    public @Nullable DeathProtection resolve(@NotNull BuildContext context) {
        DeathProtection.Builder builder = DeathProtection.deathProtection();

        Resolvable.applyResolvable(context, this.effectsResolvable, builder::addEffects);

        return builder.build();
    }

    /**
     * Writes the section the death protection loader reads: {@code death_effects} as a list of consume effect maps.
     */
    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("death-effects", Resolvable.serializeList(this.effectsResolvable));
        return map;
    }
}
