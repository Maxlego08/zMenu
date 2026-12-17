package fr.maxlego08.menu.common.utils;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads zMenu's sources: every value a call gives to a {@link Message} must be a placeholder of that message (of one
 * of them when the call chooses between two), so a renamed placeholder or a typo is found by the build and not by a
 * server owner.
 */
public class MessageCallSitesTest {

    private static final Pattern MESSAGE = Pattern.compile("\\bMessage\\.([A-Z][A-Z0-9_]+)\\b");
    private static final Pattern VALUE = Pattern.compile("\\b(?:raw|withRaw|withFormatted|withNumber|withComponent)\\(\"([^\"]+)\"");

    @Test
    public void everyValueIsAPlaceholderOfItsMessage() throws IOException {
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (Path root : List.of(Path.of("src/main/java"), Path.of("../Hooks"))) {
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(path -> path.toString().endsWith(".java") && !path.toString().contains("build")).toList()) {
                    if (file.getFileName().toString().equals("TimerBuilder.java")) continue;
                    String source = Files.readString(file);
                    for (String statement : source.split(";")) {
                        Set<String> keys = matches(VALUE, statement);
                        Set<String> messages = matches(MESSAGE, statement);
                        if (keys.isEmpty() || messages.isEmpty()) continue;
                        checked++;
                        for (String key : keys) {
                            if (messages.stream().noneMatch(name -> Message.valueOf(name).placeholders().contains(key))) {
                                problems.add(file.getFileName() + ": " + messages + " has no %" + key + "%");
                            }
                        }
                    }
                }
            }
        }
        assertTrue(checked > 50, "the sources were not found: " + checked + " calls checked");
        assertEquals(List.of(), problems);
    }

    private static Set<String> matches(Pattern pattern, String text) {
        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) found.add(matcher.group(1));
        return found;
    }
}
