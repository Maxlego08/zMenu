package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class MessageToAction extends MessageAction {
    private final TextTemplate targetPlayer;

    public MessageToAction(List<String> messages, boolean miniMessage, String targetPlayer) {
        super(messages, miniMessage);
        this.targetPlayer = TextService.text(targetPlayer);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        String parsedPlayer = TextService.render(this.targetPlayer, context.placeholders(), player);
        Player target = Bukkit.getPlayerExact(parsedPlayer);
        super.execute(target == null ? context : context.withPlayer(target));
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        super.serializeProperties(map);
        map.put("type", "message-to");
        if (!TextService.source(this.targetPlayer).isEmpty()) map.put("target-player", TextService.source(this.targetPlayer));
    }


}
