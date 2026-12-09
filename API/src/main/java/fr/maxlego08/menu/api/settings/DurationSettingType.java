package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@link Duration}s. A bare number is in the {@link #unit()} of the setting, so an option such as
 * {@code delay-milliseconds: 500} keeps its file format; text also takes units: {@code 500ms}, {@code 10s},
 * {@code 1m30s}, {@code 2h}, {@code 1d}. Created by {@link SettingTypes#duration(ChronoUnit)}.
 */
public final class DurationSettingType implements SettingType<Duration> {

    private static final Map<ChronoUnit, String> SUFFIXES = Map.of(
            ChronoUnit.MILLIS, "ms",
            ChronoUnit.SECONDS, "s",
            ChronoUnit.MINUTES, "m",
            ChronoUnit.HOURS, "h",
            ChronoUnit.DAYS, "d"
    );
    private static final List<ChronoUnit> LARGEST_FIRST = List.of(ChronoUnit.DAYS, ChronoUnit.HOURS, ChronoUnit.MINUTES, ChronoUnit.SECONDS, ChronoUnit.MILLIS);
    private static final Pattern PART = Pattern.compile("(\\d+)(ms|s|m|h|d)");
    private static final Pattern PARTS = Pattern.compile("(?:\\d+(?:ms|s|m|h|d))+");

    private final ChronoUnit unit;

    DurationSettingType(@NotNull ChronoUnit unit) {
        if (!SUFFIXES.containsKey(Objects.requireNonNull(unit, "unit"))) {
            throw new IllegalArgumentException("Unsupported duration unit " + unit + ", expected one of " + LARGEST_FIRST);
        }
        this.unit = unit;
    }

    /**
     * Returns the unit.
     *
     * @return the unit of a bare number
     */
    @NotNull
    public ChronoUnit unit() {
        return this.unit;
    }

    @Override
    public @NotNull String id() {
        return "duration";
    }

    @Override
    public @NotNull SettingResult<Duration> read(@NotNull Object raw) {
        if (raw instanceof Number || raw instanceof String) {
            return this.parse(raw.toString());
        }
        return SettingResult.error(SettingMessages.message(SettingMessages.DURATION));
    }

    @Override
    public @NotNull Object write(@NotNull Duration value) {
        Duration unitDuration = this.unit.getDuration();
        if (value.toNanos() % unitDuration.toNanos() == 0) {
            return value.dividedBy(unitDuration);
        }
        return this.format(value);
    }

    @Override
    public @NotNull SettingResult<Duration> parse(@NotNull String text) {
        String trimmed = text.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        try {
            if (!trimmed.isEmpty() && trimmed.chars().allMatch(Character::isDigit)) {
                return SettingResult.ok(Duration.of(new BigDecimal(trimmed).longValueExact(), this.unit));
            }
            if (!PARTS.matcher(trimmed).matches()) {
                return SettingResult.error(SettingMessages.message(SettingMessages.DURATION));
            }
            Duration total = Duration.ZERO;
            Matcher matcher = PART.matcher(trimmed);
            while (matcher.find()) {
                ChronoUnit partUnit = unitOf(matcher.group(2));
                total = total.plus(Duration.of(Long.parseLong(matcher.group(1)), partUnit));
            }
            return SettingResult.ok(total);
        } catch (ArithmeticException | NumberFormatException exception) {
            return SettingResult.error(SettingMessages.message(SettingMessages.TOO_LONG));
        }
    }

    @Override
    public @NotNull String format(@NotNull Duration value) {
        if (value.isZero()) {
            return "0" + SUFFIXES.get(this.unit);
        }
        StringBuilder builder = new StringBuilder();
        Duration rest = value;
        for (ChronoUnit part : LARGEST_FIRST) {
            long amount = rest.dividedBy(part.getDuration());
            if (amount > 0) {
                builder.append(amount).append(SUFFIXES.get(part));
                rest = rest.minus(part.getDuration().multipliedBy(amount));
            }
        }
        return builder.isEmpty() ? "0ms" : builder.toString();
    }

    private static ChronoUnit unitOf(String suffix) {
        for (Map.Entry<ChronoUnit, String> entry : SUFFIXES.entrySet()) {
            if (entry.getValue().equals(suffix)) {
                return entry.getKey();
            }
        }
        throw new IllegalArgumentException(suffix);
    }
}
