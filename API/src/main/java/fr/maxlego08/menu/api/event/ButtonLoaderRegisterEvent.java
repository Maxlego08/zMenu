package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * <p>The event is called when the defaults buttons will be registered</p>
 */
@SuppressWarnings("unused")
public class ButtonLoaderRegisterEvent extends MenuEvent {

    private final ButtonService buttonManager;
    private final MenuService inventoryManager;
    private final PatternManager patternManager;

    /**
     * Creates the event.
     *
     * @param buttonManager    the service button loaders are registered in
     * @param inventoryManager the menu service
     * @param patternManager   the pattern manager
     */
    public ButtonLoaderRegisterEvent(@NotNull ButtonService buttonManager, @NotNull MenuService inventoryManager,@NotNull PatternManager patternManager) {
        this.buttonManager = buttonManager;
        this.inventoryManager = inventoryManager;
        this.patternManager = patternManager;
    }

    /**
     * Returns the menu service.
     *
     * @return the menu service
     */
    @Contract(pure = true)
    @NotNull
    public MenuService getInventoryManager() {
        return this.inventoryManager;
    }

    /**
     * Returns the pattern manager.
     *
     * @return the pattern manager
     */
    @Contract(pure = true)
    @NotNull
    public PatternManager getPatternManager() {
        return this.patternManager;
    }

    /**
     * Returns the service to register button loaders in.
     *
     * @return the buttonManager
     */
    @Contract(pure = true)
    @NotNull
    public ButtonService getButtonManager() {
        return this.buttonManager;
    }
}
