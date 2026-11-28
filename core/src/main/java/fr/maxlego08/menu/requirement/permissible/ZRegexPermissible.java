package fr.maxlego08.menu.requirement.permissible;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.type.RegexPermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class ZRegexPermissible extends RegexPermissible {

    private final Pattern pattern;
    private final TextTemplate placeholder;

    public ZRegexPermissible(String regex, String placeholder, List<Action> denyActions, List<Action> successActions) {
        super(denyActions, successActions);
        this.pattern = regex == null ? null : Pattern.compile(regex);
        this.placeholder = TextService.text(placeholder);
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        return this.pattern.matcher(TextService.render(this.placeholder, placeholders, player)).find();
    }

    @Override
    public boolean isValid() {
        if (this.pattern == null) Logger.info("Regex is null !", Logger.LogType.WARNING);
        if (this.placeholder == null) Logger.info("Input is null !", Logger.LogType.WARNING);
        return this.pattern != null && this.placeholder != null;
    }

    @Override
    public Pattern getPattern() {
        return this.pattern;
    }

    @Override
    public String getPlaceholder() {
        return TextService.source(this.placeholder);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "regex");
        map.put("input", TextService.source(this.placeholder));
        map.put("regex", this.pattern.pattern());
    }
}
