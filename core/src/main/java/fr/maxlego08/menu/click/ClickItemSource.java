package fr.maxlego08.menu.click;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Finds what an item does when a player clicks with it.
 */
@FunctionalInterface
public interface ClickItemSource {

    /**
     * @param click the click
     * @return what the item does for this click, or null when it does nothing
     */
    @Nullable ClickItem find(@NotNull ItemClick click);
}
