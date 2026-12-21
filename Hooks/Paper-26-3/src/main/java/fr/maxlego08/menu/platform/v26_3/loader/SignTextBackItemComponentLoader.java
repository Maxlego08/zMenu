package fr.maxlego08.menu.platform.v26_3.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.platform.v26_3.component.SignTextComponent;

@AutoComponentLoader
@SinceVersion("26.3")
public final class SignTextBackItemComponentLoader extends SignTextItemComponentLoader {

    public SignTextBackItemComponentLoader(MenuPlugin plugin) {
        super("sign-text-back", SignTextComponent.Side.BACK, plugin);
    }
}
