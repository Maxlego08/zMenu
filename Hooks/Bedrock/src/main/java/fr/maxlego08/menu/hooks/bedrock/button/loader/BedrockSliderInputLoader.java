package fr.maxlego08.menu.hooks.bedrock.button.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.bedrock.button.input.BedrockSliderInput;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.BEDROCK_INVENTORY)
public class BedrockSliderInputLoader extends ButtonLoader {

    public BedrockSliderInputLoader(MenuPlugin plugin) {
        super(plugin, "bedrock_slider");
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        String text = configuration.getString(path + ".text", "");
        ResolvableFloat start = ResolvableFloat.auto(configuration.getString(path + ".start", "0"));
        ResolvableFloat end = ResolvableFloat.auto(configuration.getString(path + ".end", "100"));
        ResolvableFloat step = ResolvableFloat.auto(configuration.getString(path + ".step", "1"));
        ResolvableFloat initialValue = ResolvableFloat.autoOrNull(configuration.getString(path + ".initial-value"));

        return new BedrockSliderInput(text, start, end, step, initialValue);
    }
}
