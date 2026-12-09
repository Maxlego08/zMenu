package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * <p>Event called when a Button will be loaded</p>
 */
@SuppressWarnings("unused")
public class ButtonLoadEvent extends MenuEvent {

    private final YamlConfiguration configuration;
    private final String path;
    private final ButtonService buttonManager;
    private final ButtonLoader buttonLoader;
    private final Button button;

    /**
     * Creates the event.
     *
     * @param configuration the menu file the button is read from
     * @param path          the configuration path of the button section
     * @param buttonManager the button service
     * @param buttonLoader  the loader that built the button
     * @param button        the loaded button
     */
    public ButtonLoadEvent(@NotNull YamlConfiguration configuration, @NotNull String path,@NotNull ButtonService buttonManager,@NotNull ButtonLoader buttonLoader,@NotNull Button button) {
        this.configuration = configuration;
        this.path = path;
        this.buttonManager = buttonManager;
        this.buttonLoader = buttonLoader;
        this.button = button;
    }

    /**
     * Returns the menu file the button is read from.
     *
     * @return the configuration
     */
    @Contract(pure = true)
    @NotNull
    public YamlConfiguration getConfiguration() {
        return this.configuration;
    }

    /**
     * Returns the configuration path of the button section.
     *
     * @return the path
     */
    @Contract(pure = true)
    @NotNull
    public String getPath() {
        return this.path;
    }

    /**
     * Returns the button service.
     *
     * @return the button service
     */
    @Contract(pure = true)
    @NotNull
    public ButtonService getButtonManager() {
        return this.buttonManager;
    }

    /**
     * Returns the loader that built the button.
     *
     * @return the button loader
     */
    @Contract(pure = true)
    @NotNull
    public ButtonLoader getButtonLoader() {
        return this.buttonLoader;
    }

    /**
     * Returns the loaded button.
     *
     * @return the button
     */
    @Contract(pure = true)
    @NotNull
    public Button getButton() {
        return this.button;
    }
}
