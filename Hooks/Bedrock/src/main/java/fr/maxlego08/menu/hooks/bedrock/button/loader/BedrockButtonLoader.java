package fr.maxlego08.menu.hooks.bedrock.button.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.RequireSupport;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.bedrock.button.component.BasicBedrockComponentButton;
import fr.maxlego08.menu.api.bedrock.button.component.BedrockComponentButton;
import fr.maxlego08.menu.api.bedrock.BedrockImageType;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.text.TextService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

@AutoButtonLoader
@RequireSupport(RequireSupport.SupportType.BEDROCK_INVENTORY)
public class BedrockButtonLoader extends ButtonLoader {

    public BedrockButtonLoader(MenuPlugin plugin) {
        super(plugin, "bedrock_button");
    }

    @Override
    public BedrockComponentButton load(@NonNull YamlConfiguration configuration, @NonNull String path, @NonNull DefaultButtonValue defaultButtonValue) {
        String text = configuration.getString(path + ".text", "");

        String imageTypeStr = configuration.getString(path + ".image-type", "");
        ResolvableEnum<BedrockImageType> imageType = imageTypeStr.isBlank()
                ? ResolvableEnum.of(BedrockImageType.class, BedrockImageType.NONE)
                : ResolvableEnum.auto(BedrockImageType.class, imageTypeStr);

        String imageData = configuration.getString(path + ".image-value", "");

        return new BasicBedrockComponentButton(TextService.get().flow().compile(text), imageType, TextService.get().flow().compileText(imageData));
    }
}
