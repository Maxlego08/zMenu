package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.ActionHelper;
import org.bukkit.entity.Player;
import fr.robie.minimessageflow.Template;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class TitleAction extends ActionHelper {

    private final String title;
    private final String subtitle;
    private final long start;
    private final long duration;
    private final long end;
    private final transient Template titleTemplate;
    private final transient Template subtitleTemplate;

    public TitleAction(String title, String subtitle, long start, long duration, long end) {
        this.title = title;
        this.subtitle = subtitle;
        this.start = start;
        this.duration = duration;
        this.end = end;
        this.titleTemplate = compile(title);
        this.subtitleTemplate = compile(subtitle);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        player.showTitle(title(this.titleTemplate, this.subtitleTemplate, placeholders.values(), player, this.start, this.duration, this.end));
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "title");
        map.put("title", this.title);
        map.put("subtitle", this.subtitle);
        if (this.start != 0) map.put("start", this.start);
        if (this.duration != 0) map.put("duration", this.duration);
        if (this.end != 0) map.put("end", this.end);
    }

}
