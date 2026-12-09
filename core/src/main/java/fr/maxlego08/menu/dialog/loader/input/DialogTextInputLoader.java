package fr.maxlego08.menu.dialog.loader.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.dialog.button.input.DialogTextInput;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.DIALOG)
public class DialogTextInputLoader extends ButtonLoader {

    public DialogTextInputLoader(MenuPlugin plugin) {
        super(plugin, "dialog_text");
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        String label = configuration.getString(path + ".label", "");
        ResolvableInt width = ResolvableInt.auto(configuration.getString(path + ".width", "200"));
        ResolvableBoolean labelVisible = ResolvableBoolean.auto(configuration.getString(path + ".label-visible"), true);
        String defaultValue = configuration.getString(path + ".default-value", "");
        ResolvableInt maxLength = ResolvableInt.auto(configuration.getString(path + ".max-length", "32"));
        ResolvableInt multilineMaxLines = ResolvableInt.auto(configuration.getString(path + ".multiline.max-lines", "0"));
        ResolvableInt multilineHeight = ResolvableInt.auto(configuration.getString(path + ".multiline.height", "20"));

        return new DialogTextInput(label, labelVisible, defaultValue, width, maxLength, multilineMaxLines, multilineHeight);
    }
}
