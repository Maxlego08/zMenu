package fr.maxlego08.menu.api.item.click;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Which clicks with an item in the hand count: the {@code clicks}, {@code target} and {@code hand} of an
 * {@code open-with-item} and of the {@code on-click} mechanic.
 *
 * @since 1.2.0.0
 */
public final class ClickFilter {

    /**
     * The clicks a player can do with an item in the hand. Sneaking gives the {@code SHIFT_} ones.
     */
    public static final List<ClickType> CLICKS = List.of(ClickType.LEFT, ClickType.SHIFT_LEFT, ClickType.RIGHT, ClickType.SHIFT_RIGHT);

    /**
     * A right click of any hand, in the air or on a block, sneaking or not.
     */
    public static final ClickFilter DEFAULT = of(List.of(ClickType.RIGHT, ClickType.SHIFT_RIGHT), ClickTarget.BOTH, ClickHand.ANY);

    private final Map<ClickType, ClickTarget> targets;
    private final ClickHand hand;

    private ClickFilter(Map<ClickType, ClickTarget> targets, ClickHand hand) {
        this.targets = Collections.unmodifiableMap(targets);
        this.hand = hand;
    }

    /**
     * Creates a filter.
     *
     * @param clicks the clicks, among {@link #CLICKS}; the others are never done with an item in the hand
     * @param target what is clicked
     * @param hand   the hand that clicks
     * @return the filter
     */
    public static @NotNull ClickFilter of(@NotNull Collection<ClickType> clicks, @NotNull ClickTarget target, @NotNull ClickHand hand) {
        Map<ClickType, ClickTarget> targets = new EnumMap<>(ClickType.class);
        for (ClickType click : clicks) targets.put(click, target);
        return new ClickFilter(targets, hand);
    }

    /**
     * Creates the filter of the Bukkit actions an {@code open-with-item} listed before 1.2.0.0. Each button keeps its own
     * target, and sneaking changes nothing.
     *
     * @param actions the actions; {@link Action#PHYSICAL} is not a click and is left out
     * @return the filter, for both hands
     */
    public static @NotNull ClickFilter ofActions(@NotNull Collection<Action> actions) {
        Map<ClickType, ClickTarget> targets = new EnumMap<>(ClickType.class);
        for (Action action : actions) {
            if (action == Action.PHYSICAL) continue;
            ClickTarget target = action == Action.LEFT_CLICK_AIR || action == Action.RIGHT_CLICK_AIR ? ClickTarget.AIR : ClickTarget.BLOCK;
            for (ClickType click : action.isLeftClick() ? CLICKS.subList(0, 2) : CLICKS.subList(2, 4)) {
                targets.merge(click, target, (first, second) -> first == second ? first : ClickTarget.BOTH);
            }
        }
        return new ClickFilter(targets, ClickHand.ANY);
    }

    /**
     * Tells whether a click counts.
     *
     * @param click   the click, one of {@link #CLICKS}
     * @param clicked what was clicked: {@link ClickTarget#AIR}, {@link ClickTarget#BLOCK} or {@link ClickTarget#ENTITY}
     * @param hand    the hand that clicked
     * @return true when it does
     */
    @Contract(pure = true)
    public boolean accepts(@NotNull ClickType click, @NotNull ClickTarget clicked, @NotNull EquipmentSlot hand) {
        ClickTarget target = this.targets.get(click);
        return target != null && target.includes(clicked) && this.hand.includes(hand);
    }

    /**
     * Tells whether a click can count for this filter and another one.
     *
     * @param other the other filter
     * @return true when there is such a click
     */
    @Contract(pure = true)
    public boolean overlaps(@NotNull ClickFilter other) {
        if (this.hand != other.hand && this.hand != ClickHand.ANY && other.hand != ClickHand.ANY) return false;
        for (Map.Entry<ClickType, ClickTarget> entry : this.targets.entrySet()) {
            ClickTarget target = other.targets.get(entry.getKey());
            if (target == null) continue;
            for (ClickTarget clicked : List.of(ClickTarget.AIR, ClickTarget.BLOCK, ClickTarget.ENTITY)) {
                if (entry.getValue().includes(clicked) && target.includes(clicked)) return true;
            }
        }
        return false;
    }

    /**
     * Returns the clicks that count.
     *
     * @return the clicks, unmodifiable
     */
    @Contract(pure = true)
    public @NotNull Set<ClickType> clicks() {
        return this.targets.keySet();
    }

    /**
     * Returns what a click must be on.
     *
     * @param click the click
     * @return its target, or null when this click never counts
     */
    @Contract(pure = true)
    public @Nullable ClickTarget target(@NotNull ClickType click) {
        return this.targets.get(click);
    }

    /**
     * Returns the hand that must click.
     *
     * @return the hand
     */
    @Contract(pure = true)
    public @NotNull ClickHand hand() {
        return this.hand;
    }

    /**
     * Writes the filter to a section: {@code clicks}, and {@code target} and {@code hand} when they are not the default.
     * Buttons with different targets, or no click at all, which only old files have, are written as {@code actions}.
     *
     * @param section the section
     */
    public void serialize(@NotNull ConfigurationSection section) {
        Set<ClickTarget> used = Set.copyOf(this.targets.values());
        if (used.size() != 1) {
            section.set("actions", this.actions());
        } else {
            section.set("clicks", this.targets.keySet().stream().map(Enum::name).toList());
            ClickTarget target = used.iterator().next();
            if (target != ClickTarget.BOTH) section.set("target", target.name().toLowerCase(Locale.ROOT));
        }
        if (this.hand != ClickHand.ANY) section.set("hand", this.hand.name().toLowerCase(Locale.ROOT));
    }

    private List<String> actions() {
        List<String> actions = new ArrayList<>();
        for (ClickType click : List.of(ClickType.LEFT, ClickType.RIGHT)) {
            ClickTarget target = this.targets.get(click);
            if (target == null) continue;
            if (target.includes(ClickTarget.AIR)) actions.add(click.name() + "_CLICK_AIR");
            if (target.includes(ClickTarget.BLOCK)) actions.add(click.name() + "_CLICK_BLOCK");
        }
        return actions;
    }

    @Override
    public boolean equals(Object object) {
        return object instanceof ClickFilter other && this.hand == other.hand && this.targets.equals(other.targets);
    }

    @Override
    public int hashCode() {
        return 31 * this.targets.hashCode() + this.hand.hashCode();
    }

    @Override
    public String toString() {
        return "ClickFilter[targets=" + this.targets + ", hand=" + this.hand + "]";
    }
}
