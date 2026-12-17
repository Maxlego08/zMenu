package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistry;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableMusicInstrument;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.MusicInstrument;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code instrument} data component: the sound of a goat horn.
 */
@SuppressWarnings("unused")
public class InstrumentComponent extends ItemComponent {
    private final @Nullable ResolvableMusicInstrument instrument;

    /**
     * Creates the component from an instrument key or placeholder expression.
     *
     * @param instrument the key of the instrument in the instrument registry
     */
    public InstrumentComponent(@NotNull String instrument) {
        this.instrument = new ResolvableMusicInstrument(ResolvableRegistry.autoOrNull(instrument, RegistryKey.INSTRUMENT));
    }

    /**
     * Creates the component.
     *
     * @param instrument the instrument
     */
    public InstrumentComponent(@NotNull ResolvableMusicInstrument instrument) {
        this.instrument = instrument;
    }

    /**
     * Returns the instrument.
     *
     * @return the instrument
     */
    public @Nullable ResolvableMusicInstrument getInstrument() {
        return this.instrument;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.instrument, musicInstrument -> itemStack.setData(DataComponentTypes.INSTRUMENT, musicInstrument));
    }

    /**
     * The instrument's key for a registry instrument, or the section of a custom one.
     */
    @Override
    public @Nullable Object serialize() {
        return this.instrument == null ? null : this.instrument.serialize();
    }
}
