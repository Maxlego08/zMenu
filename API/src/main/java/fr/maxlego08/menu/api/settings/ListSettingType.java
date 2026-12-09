package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Immutable lists of another {@link SettingType}. Created by {@link SettingTypes#list(SettingType)}.
 * <p>
 * In a file, a YAML list (a single value is read as a list of one). An element that cannot be read is left out and
 * reported, the others are kept. As text, one element per line, blank lines skipped; any invalid line refuses the text.
 *
 * @param <E> the type of the elements
 */
public final class ListSettingType<E> implements SettingType<List<E>> {

    private final SettingType<E> elementType;

    ListSettingType(@NotNull SettingType<E> elementType) {
        this.elementType = Objects.requireNonNull(elementType, "elementType");
    }

    /**
     * Returns the element type.
     *
     * @return the type of the elements
     */
    @NotNull
    public SettingType<E> elementType() {
        return this.elementType;
    }

    @Override
    public @NotNull String id() {
        return "list";
    }

    @Override
    public @NotNull SettingResult<List<E>> read(@NotNull Object raw) {
        List<?> elements = raw instanceof List<?> list ? list : List.of(raw);
        List<E> values = new ArrayList<>(elements.size());
        List<SettingMessage> problems = new ArrayList<>();
        for (int index = 0; index < elements.size(); index++) {
            Object element = elements.get(index);
            SettingResult<E> result = element == null ? SettingResult.error(SettingMessages.message(SettingMessages.EMPTY_ENTRY)) : this.elementType.read(element);
            if (result.hasValue()) {
                values.add(result.value());
            }
            for (SettingMessage problem : result.problems()) {
                problems.add(SettingMessages.message(SettingMessages.ENTRY, "index", index + 1, "value", String.valueOf(element), "problem", problem));
            }
        }
        return SettingResult.partial(List.copyOf(values), problems);
    }

    @Override
    public @NotNull Object write(@NotNull List<E> value) {
        List<Object> written = new ArrayList<>(value.size());
        for (E element : value) {
            written.add(this.elementType.write(element));
        }
        return written;
    }

    @Override
    public @NotNull SettingResult<List<E>> parse(@NotNull String text) {
        List<E> values = new ArrayList<>();
        int number = 0;
        for (String line : text.split("\\R")) {
            number++;
            if (line.isBlank()) {
                continue;
            }
            SettingResult<E> result = this.elementType.parse(line.trim());
            if (!result.isSuccess()) {
                return SettingResult.error(SettingMessages.message(SettingMessages.LINE, "index", number, "value", line.trim(), "problem", result.problems().getFirst()));
            }
            values.add(result.value());
        }
        return SettingResult.ok(List.copyOf(values));
    }

    @Override
    public @NotNull String format(@NotNull List<E> value) {
        List<String> lines = new ArrayList<>(value.size());
        for (E element : value) {
            lines.add(this.elementType.format(element));
        }
        return String.join("\n", lines);
    }
}
