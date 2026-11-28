package fr.maxlego08.menu.requirement.permissible;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.type.PlayerNamePermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ZPlayerNamePermissible extends PlayerNamePermissible {

    private final TextTemplate playerName;

    public ZPlayerNamePermissible(String playerName, List<Action> denyActions, List<Action> successActions) {
        super(denyActions, successActions);
        this.playerName = TextService.text(playerName);
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        String name = TextService.render(this.playerName, placeholders, player);
        return this.isMinecraftName(name);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "playername");
        if (this.playerName != null) map.put("player-name", TextService.source(this.playerName));
    }

    @Override
    public boolean isValid() {
        return this.playerName != null;
    }

    @Override
    public String getPlayerName() {
        return TextService.source(this.playerName);
    }

    protected boolean isMinecraftName(String username) {
        String MINECRAFT_USERNAME_REGEX = "^[a-zA-Z0-9_]{3,16}$";
        Pattern pattern = Pattern.compile(MINECRAFT_USERNAME_REGEX);
        Matcher matcher = pattern.matcher(username);
        return matcher.matches();
    }
}
