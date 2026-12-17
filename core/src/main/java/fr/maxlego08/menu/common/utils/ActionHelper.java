package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.placeholder.PlaceholderParser;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
import fr.robie.minimessageflow.TextTemplate;
import fr.robie.minimessageflow.Values;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public abstract class ActionHelper extends Action {

    /**
     * Compiles an action's text once, with zMenu's instance.
     *
     * @param text the text as written, or null
     * @return the template, or null for null text
     */
    protected static @Nullable Template compile(@Nullable String text) {
        return text == null ? null : TextService.get().flow().compile(text);
    }

    /**
     * Compiles an action's lines once, with zMenu's instance.
     *
     * @param lines the lines as written, or null
     * @return the templates, empty for null lines
     */
    protected static @NotNull TemplateList compile(@Nullable List<String> lines) {
        return TextService.get().flow().compileList(lines == null ? List.of() : lines);
    }

    /**
     * Renders a template for a player, an empty component for none.
     */
    protected static @NotNull Component render(@Nullable Template template, @NotNull Values values, @Nullable Player player) {
        return template == null ? Component.empty() : template.render(values, player);
    }

    /**
     * A title rendered for a player, its times given in milliseconds.
     */
    protected static @NotNull Title title(@Nullable Template title, @Nullable Template subtitle, @NotNull Values values, @Nullable Player player,
                                          long start, long duration, long end) {
        Title.Times times = Title.Times.times(Duration.ofMillis(start), Duration.ofMillis(duration), Duration.ofMillis(end));
        return Title.title(render(title, values, player), render(subtitle, values, player), times);
    }

    /**
     * The lines rendered for a player with the menu's values and PlaceholderAPI, a line holding a line break giving
     * several. A value a player typed is placed as written: its placeholders are never read, and its line breaks
     * become spaces, so that it cannot add a line (a command) of its own.
     */
    protected static @NotNull List<String> render(@NotNull List<TextTemplate> templates, @NotNull Placeholders placeholders, @Nullable Player player) {
        Values values = singleLineRawValues(placeholders).values();
        List<String> lines = new ArrayList<>(templates.size());
        for (TextTemplate template : templates) {
            String line = template.render(values, player);
            if (line.indexOf('\n') < 0) {
                lines.add(line);
            } else {
                Collections.addAll(lines, line.split("\n"));
            }
        }
        return lines;
    }

    private static @NotNull Placeholders singleLineRawValues(@NotNull Placeholders placeholders) {
        Placeholders singleLine = null;
        for (Map.Entry<String, String> entry : placeholders.flatten().entrySet()) {
            String value = entry.getValue();
            if (value == null || (value.indexOf('\n') < 0 && value.indexOf('\r') < 0) || !placeholders.isRaw(entry.getKey())) continue;
            if (singleLine == null) singleLine = placeholders.child();
            singleLine.registerRaw(entry.getKey(), value.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' '));
        }
        return singleLine == null ? placeholders : singleLine;
    }

    protected String papi(String string, Player player) {
        if (string == null || !string.contains("%")) return string;
        return PlaceholderParser.parse(player, string);
    }

    protected List<String> papi(List<String> strings, Player player) {
        return PlaceholderParser.parse(player, strings);
    }

}
