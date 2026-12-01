package fr.maxlego08.menu.dialog.loader.body;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.dialog.button.body.DialogItemBody;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

import java.util.List;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.DIALOG)
public class DialogItemBodyLoader extends ButtonLoader {

    public DialogItemBodyLoader(MenuPlugin plugin) {
        super(plugin, "dialog_item", "item");
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        ResolvableInt width = ResolvableInt.auto(configuration.getString(path + ".width", "128"));
        ResolvableInt height = ResolvableInt.auto(configuration.getString(path + ".height", "128"));
        ResolvableBoolean showDecoration = ResolvableBoolean.auto(configuration.getString(path + ".show-decoration"), true);
        ResolvableBoolean showTooltip = ResolvableBoolean.auto(configuration.getString(path + ".show-tooltip"), true);
        List<String> descriptionMessages = configuration.getStringList(path+".description.messages");
        ResolvableInt descriptionWidth = ResolvableInt.auto(configuration.getString(path + ".description.width", "512"));

        return new DialogItemBody(descriptionMessages, descriptionWidth, showDecoration, showTooltip, width, height);
    }
}
