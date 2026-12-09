package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.api.text.MessageType;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A message as {@code messages.yml} gives it, compiled once.
 *
 * @param type     where it is shown
 * @param lines    its text, one entry per line
 * @param templates each line compiled
 * @param prefixed each line compiled after zMenu's prefix
 * @param texts    each line compiled as text, for the console and plain strings
 */
public record CompiledMessage(@NotNull MessageType type, @NotNull List<String> lines, @NotNull List<Template> templates,
                              @NotNull List<Template> prefixed, @NotNull List<TextTemplate> texts) {

    public CompiledMessage {
        lines = List.copyOf(lines);
        templates = List.copyOf(templates);
        prefixed = List.copyOf(prefixed);
        texts = List.copyOf(texts);
    }
}
