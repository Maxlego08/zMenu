package fr.maxlego08.menu.common.utils.builder;

import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;

/**
 * Formats a duration in seconds or milliseconds with the {@code time-*} messages, from seconds up to years (a month is
 * 30 days, a year 365). The messages name their values: {@code %years% %months% %days% %hours% %minutes% %seconds%}
 * (two digits) and the unit words {@code %year% %month% %day% %hour% %minute% %second%} (singular for 0 and 1).
 * A unit at {@code 00} is left out.
 */
public class TimerBuilder {

    private static final long MINUTE = 60L;
    private static final long HOUR = 3600L;
    private static final long DAY = 86400L;
    private static final long MONTH = 2592000L;
    private static final long YEAR = 31536000L;

    public static String getStringTime(long second) {
        if (second < MINUTE) {
            return getFormatLongSecondes(second * 1000L);
        } else if (second < HOUR) {
            return getFormatLongMinutes(second * 1000L);
        } else if (second < DAY) {
            return getFormatLongHours(second * 1000L);
        } else if (second < MONTH) {
            return getFormatLongDays(second * 1000L);
        } else if (second < YEAR) {
            return getFormatLongMonths(second * 1000L);
        } else {
            return getFormatLongYears(second * 1000L);
        }
    }

    public static String getFormatLongYears(long millis) {
        long totalSecs = millis / 1000L;
        return render(Message.TIME_YEAR, totalSecs / YEAR, (totalSecs % YEAR) / MONTH, (totalSecs % MONTH) / DAY,
                (totalSecs % DAY) / HOUR, (totalSecs % HOUR) / MINUTE, totalSecs % MINUTE);
    }

    public static String getFormatLongMonths(long millis) {
        long totalSecs = millis / 1000L;
        return render(Message.TIME_MONTH, 0, totalSecs / MONTH, (totalSecs % MONTH) / DAY, (totalSecs % DAY) / HOUR,
                (totalSecs % HOUR) / MINUTE, totalSecs % MINUTE);
    }

    public static String getFormatLongDays(long millis) {
        long totalSecs = millis / 1000L;
        return render(Message.TIME_DAY, 0, 0, totalSecs / DAY, (totalSecs % DAY) / HOUR, (totalSecs % HOUR) / MINUTE, totalSecs % MINUTE);
    }

    public static String getFormatLongHours(long millis) {
        long totalSecs = millis / 1000L;
        return render(Message.TIME_HOUR, 0, 0, 0, totalSecs / HOUR, (totalSecs % HOUR) / MINUTE, totalSecs % MINUTE);
    }

    public static String getFormatLongMinutes(long millis) {
        long totalSecs = millis / 1000L;
        return render(Message.TIME_MINUTE, 0, 0, 0, 0, (totalSecs % HOUR) / MINUTE, totalSecs % MINUTE);
    }

    public static String getFormatLongSecondes(long millis) {
        long totalSecs = millis / 1000L;
        return render(Message.TIME_SECOND, 0, 0, 0, 0, 0, totalSecs % MINUTE);
    }

    /**
     * @return the hours, minutes and seconds as {@code time-hour-simple} writes them ({@code 01:02:03})
     */
    public static String getFormatSimple(long seconds) {
        return render(Message.TIME_HOUR_SIMPLE, 0, 0, 0, seconds / HOUR, (seconds % HOUR) / MINUTE, seconds % MINUTE);
    }

    private static String render(Message message, long years, long months, long days, long hours, long minutes, long seconds) {
        Placeholders values = new Placeholders()
                .withRaw("years", twoDigits(years)).withRaw("year", unit(years, Message.FORMAT_YEAR, Message.FORMAT_YEARS))
                .withRaw("months", twoDigits(months)).withRaw("month", unit(months, Message.FORMAT_MONTH, Message.FORMAT_MONTHS))
                .withRaw("days", twoDigits(days)).withRaw("day", unit(days, Message.FORMAT_DAY, Message.FORMAT_DAYS))
                .withRaw("hours", twoDigits(hours)).withRaw("hour", unit(hours, Message.FORMAT_HOUR, Message.FORMAT_HOURS))
                .withRaw("minutes", twoDigits(minutes)).withRaw("minute", unit(minutes, Message.FORMAT_MINUTE, Message.FORMAT_MINUTES))
                .withRaw("seconds", twoDigits(seconds)).withRaw("second", unit(seconds, Message.FORMAT_SECOND, Message.FORMAT_SECONDS));
        return withoutZeros(MessageUtils.text(message, values, null));
    }

    private static String twoDigits(long value) {
        return value < 10 && value >= 0 ? "0" + value : Long.toString(value);
    }

    private static String unit(long value, Message singular, Message plural) {
        return MessageUtils.text(value <= 1 ? singular : plural);
    }

    /**
     * Strips the zero-value chunks ("00 seconds", etc.).
     */
    public static String withoutZeros(String message) {
        for (Message unit : new Message[]{Message.FORMAT_SECOND, Message.FORMAT_MINUTE, Message.FORMAT_HOUR, Message.FORMAT_DAY,
                Message.FORMAT_MONTH, Message.FORMAT_YEAR}) {
            message = message.replace(" 00 " + MessageUtils.text(unit), "");
        }
        return message.trim();
    }
}
