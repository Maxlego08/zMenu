package fr.maxlego08.menu.hooks.bedrock.button.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.bedrock.button.component.BasicBedrockComponentButton;
import fr.maxlego08.menu.api.bedrock.button.component.BedrockComponentButton;
import fr.maxlego08.menu.api.bedrock.BedrockImageType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

import java.util.Locale;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.BEDROCK_INVENTORY)
public class BedrockButtonLoader extends ButtonLoader {

    public BedrockButtonLoader(MenuPlugin plugin) {
        super(plugin, "bedrock_button");
    }

    @Override
    public BedrockComponentButton load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        String text = configuration.getString(path + ".text", "");

        // Type d'image
        BedrockImageType imageType;
        String imageTypeStr = configuration.getString(path + ".image-type", "");
        try {
            imageType = BedrockImageType.valueOf(imageTypeStr.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            imageType = BedrockImageType.NONE;
        }

        // Données de l'image
        String imageData = configuration.getString(path + ".image-value", "");

        return new BasicBedrockComponentButton(text, imageType, imageData);
    }
}
