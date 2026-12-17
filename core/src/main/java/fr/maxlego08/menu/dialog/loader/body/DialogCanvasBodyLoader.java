package fr.maxlego08.menu.dialog.loader.body;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.dialog.button.body.DialogCanvasBody;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElementLoader;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasValue;
import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.dialog.canvas.ZCanvasBuilder;
import fr.maxlego08.menu.dialog.canvas.element.ConditionalElement;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads {@code dialog-canvas} bodies:
 *
 * <pre>
 * shop:
 *   type: dialog-canvas
 *   width: 320          # or a placeholder; 200 when it gives something else
 *   height: 180         # or a placeholder; 90 when it gives something else
 *   fallback:
 *     - "&lt;gold&gt;Shop"
 *   elements:
 *     title:
 *       type: text
 *       ...
 * </pre>
 * Every element also accepts {@code visible} and {@code view-requirement}, see {@link ConditionalElement}.
 */
@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.DIALOG)
public class DialogCanvasBodyLoader extends ButtonLoader {

    private final MenuPlugin menuPlugin;

    public DialogCanvasBodyLoader(MenuPlugin plugin) {
        super(plugin, "dialog-canvas", "canvas");
        this.menuPlugin = plugin;
    }

    @Override
    public Button load(@NotNull LoadContext context) {
        return this.load(context.configuration(), context.path(), context.file());
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        return this.load(configuration, path, defaultButtonValue.getFile());
    }

    /**
     * @param file The file of the dialog, given to the elements as their source: in their error messages and to
     *             load their actions. Null to give the path instead.
     */
    private Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @Nullable File file) {
        String source = file == null ? path : file.getPath();
        CanvasManager canvasManager = this.menuPlugin.getCanvasManager();
        if (canvasManager == null) throw new DialogException("The dialog body " + path + " is a canvas, which needs dialog support");

        ConfigurationSection body = configuration.getConfigurationSection(path);
        if (body == null || !body.contains("width") || !body.contains("height")) {
            throw new DialogException("The canvas " + path + " needs a width from 1 to " + ZCanvasBuilder.MAX_WIDTH + " and a height");
        }
        String where = "The canvas " + path;
        String itemRender = body.getString("item-render", "glyph");
        if (!itemRender.equalsIgnoreCase("glyph") && !itemRender.equalsIgnoreCase("item")) {
            throw new DialogException(where + " has item-render: " + itemRender + ", which is glyph or item");
        }
        CanvasValue<Integer> width = CanvasValue.number(body, "width", 200, 1, ZCanvasBuilder.MAX_WIDTH, where);
        CanvasValue<Integer> height = CanvasValue.number(body, "height", 90, 1, 4096, where);

        List<CanvasElement> elements = new ArrayList<>();
        ConfigurationSection elementsSection = configuration.getConfigurationSection(path + ".elements");
        if (elementsSection != null) {
            for (String name : elementsSection.getKeys(false)) {
                ConfigurationSection section = elementsSection.getConfigurationSection(name);
                if (section == null) throw new DialogException("The canvas element " + name + " of " + path + " must be a section");
                String type = section.getString("type");
                if (type == null) throw new DialogException("The canvas element " + name + " of " + path + " needs a type");
                CanvasElementLoader loader = canvasManager.getElementLoader(type)
                        .orElseThrow(() -> new DialogException("The canvas element " + name + " of " + path + " has the unknown type " + type));
                elements.add(ConditionalElement.load(this.menuPlugin, loader, name, section, source));
            }
        }

        return new DialogCanvasBody(width, height, elements, configuration.getStringList(path + ".fallback"));
    }
}
