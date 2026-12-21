package fr.maxlego08.menu.hooks.bedrock.loader;

import fr.maxlego08.menu.api.config.load.ButtonDefaults;
import fr.maxlego08.menu.loader.ZButtonLoader;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;

public abstract class BedrockDynamicAbstractLoader extends ButtonLoader {

    protected final MenuPlugin plugin;

    public BedrockDynamicAbstractLoader(@NotNull MenuPlugin plugin, @NotNull String name) {
        super(plugin, name);
        this.plugin = plugin;
    }

    @Override
    public @Nullable Button load(@NotNull YamlConfiguration configuration, @NotNull String path, @NotNull DefaultButtonValue defaultButtonValue) {
        String start = configuration.getString(path + "start");
        String end = configuration.getString(path + "end");

        Loader<Button> loaderButton = this.plugin.getButtonManager().getLoaderButton(this.plugin, defaultButtonValue.getFile(), 1, Collections.emptyMap());
        try {
            String cleanPath = path.replaceAll("\\.+$", "");

            String buttonName = cleanPath.contains(".")
                    ? cleanPath.substring(cleanPath.lastIndexOf('.') + 1)
                    : cleanPath;
            Button button = ((ZButtonLoader) loaderButton).load(ZLoadContext.of(this.plugin, this.plugin, defaultButtonValue.getFile(), configuration).at(path + this.getChildPath()).withButtonDefaults(ButtonDefaults.from(defaultButtonValue)), buttonName);
            return this.wrap(button, buttonName, start, end);
        } catch (Exception e) {
            return null;
        }
    }

    protected abstract String getChildPath();

    @Nullable
    protected abstract Button wrap(Button button, String buttonName, String start, String end);

    public static int stringToInt(@NotNull TextTemplate number, @NotNull Placeholders placeholders, @NotNull Player player) {
        try {
            return Integer.parseInt(number.render(placeholders.values(), player));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
