package fr.maxlego08.menu.dialog.loader.input;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.dialog.button.input.DialogNumberRangeInput;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.DIALOG)
public class DialogNumberRangeInputLoader extends ButtonLoader {

    public DialogNumberRangeInputLoader(MenuPlugin plugin) {
        super(plugin, "dialog_number_range");
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        String label = configuration.getString(path + ".label", "");
        ResolvableInt width = ResolvableInt.auto(configuration.getString(path + ".width", "200"));
        ResolvableFloat start = ResolvableFloat.auto(configuration.getString(path + ".start", "0"));
        ResolvableFloat end = ResolvableFloat.auto(configuration.getString(path + ".end", "100"));
        ResolvableFloat step = ResolvableFloat.auto(configuration.getString(path + ".step", "1"));
        ResolvableFloat initialValue = ResolvableFloat.autoOrNull(configuration.getString(path + ".initial-value"));
        String labelFormat = configuration.getString(path + ".label-format", "options.generic_value");

        return new DialogNumberRangeInput(label, width, labelFormat, start, end, step, initialValue);
    }
}
