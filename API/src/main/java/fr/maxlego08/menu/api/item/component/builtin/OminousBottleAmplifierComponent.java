package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.OminousBottleAmplifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code ominous_bottle_amplifier} data component: the amplifier of the Bad Omen effect given by an ominous bottle.
 */
@SuppressWarnings("unused")
public class OminousBottleAmplifierComponent extends ItemComponent {
    private final ResolvableInt amplifier;

    /**
     * Creates the component with a fixed value.
     *
     * @param amplifier the effect amplifier, from 0 to 4
     */
    public OminousBottleAmplifierComponent(int amplifier) {
        this.amplifier = ResolvableInt.of(amplifier);
    }

    /**
     * Creates the component.
     *
     * @param amplifier the effect amplifier, from 0 to 4
     */
    public OminousBottleAmplifierComponent(ResolvableInt amplifier) {
        this.amplifier = amplifier;
    }

    /**
     * Returns the effect amplifier.
     *
     * @return the amplifier
     */
    public ResolvableInt getAmplifier() {
        return this.amplifier;
    }

    @Override
    public @Nullable Object serialize() {
        return this.amplifier.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, amplifier -> itemStack.setData(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER, OminousBottleAmplifier.amplifier(amplifier)), this.amplifier);
    }
}
