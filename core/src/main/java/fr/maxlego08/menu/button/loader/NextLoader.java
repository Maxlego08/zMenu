package fr.maxlego08.menu.button.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.config.load.ButtonDefaults;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.button.buttons.ZNextButton;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

@AutoButtonLoader
public class NextLoader extends ButtonLoader {

    private final MenuService manager;

    public NextLoader(MenuPlugin plugin) {
        super(plugin, "next");
        this.manager = plugin.getInventoryManager();
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        return new ZNextButton(this.manager);
    }

    /**
     * A {@code next} button shows on every page unless its section says otherwise.
     */
    @Override
    public @NotNull ButtonDefaults buttonDefaults(@NotNull ButtonDefaults defaults) {
        DefaultButtonValue value = defaults.toValue();
        value.setPermanent(true);
        return ButtonDefaults.from(value);
    }
}
