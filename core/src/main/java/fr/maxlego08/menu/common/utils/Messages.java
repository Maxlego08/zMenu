package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.api.text.MessageType;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.MiniMessageFlow;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The messages zMenu sends, as {@code messages.yml} gives them, compiled once. {@link #install} replaces every message
 * at once, so a reload never shows half old and half new messages; before the first install (and for the messages a
 * file does not give) the English text of {@link Message} is used.
 */
public final class Messages {

    private static final AtomicReference<Map<Message, CompiledMessage>> CURRENT = new AtomicReference<>();

    private Messages() {
    }

    /**
     * A message as the server writes it: where it is shown and its lines.
     *
     * @param type  where it is shown
     * @param lines its text, one entry per line
     */
    public record Source(@NotNull MessageType type, @NotNull List<String> lines) {

        public Source {
            lines = List.copyOf(lines);
        }

        /**
         * @param message a message
         * @return its English text and type
         */
        @NotNull
        public static Source of(@NotNull Message message) {
            return new Source(message.defaultType(), message.defaultLines());
        }
    }

    /**
     * @param message a message
     * @return the message as compiled from the installed texts
     */
    @NotNull
    public static CompiledMessage get(@NotNull Message message) {
        Map<Message, CompiledMessage> current = CURRENT.get();
        if (current == null) {
            current = compile(Map.of());
            CURRENT.compareAndSet(null, current);
            current = CURRENT.get();
        }
        return current.get(message);
    }

    /**
     * Compiles and installs the texts of the messages; a message missing from the map uses its English text.
     *
     * @param sources the texts read from {@code messages.yml}
     */
    public static void install(@NotNull Map<Message, Source> sources) {
        CURRENT.set(compile(sources));
    }

    /**
     * @param sources the texts read from {@code messages.yml}
     * @return every message compiled, the English text for the missing ones
     */
    @NotNull
    public static Map<Message, CompiledMessage> compile(@NotNull Map<Message, Source> sources) {
        MiniMessageFlow flow = TextService.get().flow();
        Source prefixSource = sources.getOrDefault(Message.PREFIX, Source.of(Message.PREFIX));
        String prefix = prefixSource.lines().isEmpty() ? "" : prefixSource.lines().getFirst();
        Map<Message, CompiledMessage> compiled = new EnumMap<>(Message.class);
        for (Message message : Message.values()) {
            Source source = sources.getOrDefault(message, Source.of(message));
            List<String> lines = source.lines().isEmpty() ? message.defaultLines() : source.lines();
            compiled.put(message, new CompiledMessage(source.type(), lines,
                    lines.stream().map(flow::compile).toList(),
                    lines.stream().map(line -> flow.compile(prefix + line)).toList(),
                    lines.stream().map(flow::compileText).toList()));
        }
        return Collections.unmodifiableMap(compiled);
    }
}
