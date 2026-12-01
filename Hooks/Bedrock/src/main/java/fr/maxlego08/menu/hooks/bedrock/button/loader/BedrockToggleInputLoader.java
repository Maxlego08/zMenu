package fr.maxlego08.menu.hooks.bedrock.button.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.bedrock.button.input.BedrockToggleInput;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.BEDROCK_INVENTORY)
public class BedrockToggleInputLoader extends ButtonLoader {

    public BedrockToggleInputLoader(MenuPlugin plugin) {
        super(plugin, "bedrock_toggle");
    }

    @Override
    public Button load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        String text = configuration.getString(path + ".text", "");
        ResolvableBoolean defaultValue = ResolvableBoolean.auto(configuration.getString(path + ".initial-value"), true);

        return new BedrockToggleInput(text, defaultValue);
    }
}
