package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * An equipment slot, given by its {@link EquipmentSlot} name (case-insensitive) or a placeholder expression; an unknown
 * name resolves to null.
 */
public final class ResolvableEquipmentSlot extends ParsableResolvable<EquipmentSlot> {

    private ResolvableEquipmentSlot(@Nullable EquipmentSlot resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed slot.
     *
     * @param value the slot
     * @return the resolvable
     */
    public static @NotNull ResolvableEquipmentSlot of(@NotNull EquipmentSlot value) {
        return new ResolvableEquipmentSlot(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, matched to a slot name at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableEquipmentSlot of(@NotNull String expression) {
        return new ResolvableEquipmentSlot(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a slot name, a fixed slot otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableEquipmentSlot auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableEquipmentSlot(null, value);
        }
        return auto(value, s -> EquipmentSlot.valueOf(s.toUpperCase(Locale.ROOT)), ResolvableEquipmentSlot::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableEquipmentSlot autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> EquipmentSlot.valueOf(s.toUpperCase(Locale.ROOT)), ResolvableEquipmentSlot::new);
    }

    @Override
    protected @Nullable EquipmentSlot parse(@NotNull String value) {
        try {
            return EquipmentSlot.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
