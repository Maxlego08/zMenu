package fr.maxlego08.menu.benchmarks;

import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.placeholder.ZPlaceholderService;
import org.bukkit.OfflinePlayer;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code %zmenu_…%} lookups before and after the placeholder rewrite. The placeholders give a fixed value, so only
 * the lookup and the text reading are measured.
 *
 * <ul>
 *   <li>{@code legacy*}: a copy of the removed {@code LocalPlaceholder}: a synchronized check of the pending list,
 *   a copy of every placeholder, a scan for the longest prefix; text read with a regular expression and
 *   {@code String.replace} per match.</li>
 *   <li>{@code service*}: {@link ZPlaceholderService}: exact map, then one map lookup per prefix length; text read by
 *   one scanner.</li>
 * </ul>
 * {@code extra}: placeholders registered by addons on top of zMenu's own.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class PlaceholderLookupBenchmark {

    private static final List<String> ZMENU = List.of(
            "test", "player_page", "player_next_page", "player_previous_page", "player_max_page", "player_previous_inventories",
            "pagination_page_", "pagination_page_one_indexed_", "pagination_next_page_", "pagination_previous_page_",
            "pagination_max_page_", "math_", "formatted_math_", "statistic_hours_played", "statistic_time_played",
            "global_placeholders_", "time_unix_timestamp", "time_next_day_unix_timestamp", "time_today_start_unix_timestamp",
            "player_empty_slots", "player_item_count_", "item_", "argument_", "canvas_", "input",
            "player_key_exist_", "player_value_", "player_expire_format_", "player_expire_", "player_is_expired_",
            "server_key_exist_", "server_value_", "server_expire_format_", "server_expire_", "server_is_expired_",
            "global_key_exist_", "global_value_", "global_expire_format_", "global_expire_", "global_is_expired_");

    private static final List<String> KEYS = List.of(
            "player_page", "pagination_page_one_indexed_shop", "player_value_coins", "item_player:0_material",
            "global_value_event", "argument_target", "time_unix_timestamp", "unknown_key");

    private static final List<String> LORE = List.of(
            "&7Page &f%zmenu_player_page%&7/&f%zmenu_player_max_page%",
            "",
            "&7Coins: &e%zmenu_player_value_coins%",
            "&7Event: %zmenu_global_value_event%",
            "&8» &7Click to open",
            "",
            "&7Held: &f%zmenu_item_player:0_material%",
            "&7Price: &a100$",
            "&7Stock: &f12",
            "<gradient:#ff5555:#55ff55>Limited offer</gradient>");

    @Param({"0", "200"})
    public int extra;

    private Legacy legacy;
    private ZPlaceholderService service;
    private int next;

    @Setup
    public void setup() {
        List<String> names = new ArrayList<>(ZMENU);
        for (int i = 0; i < this.extra; i++) names.add("addon" + (i % 20) + "_value" + i + "_");

        this.legacy = new Legacy();
        List<ZMenuPlaceholder> placeholders = new ArrayList<>();
        for (String name : names) {
            this.legacy.register(name, (player, argument) -> "42");
            placeholders.add(ZMenuPlaceholder.prefix(name).text(context -> "42"));
        }
        this.service = new ZPlaceholderService(() -> placeholders, Logger.getAnonymousLogger());
    }

    private String key() {
        String key = KEYS.get(this.next);
        this.next = (this.next + 1) % KEYS.size();
        return key;
    }

    @Benchmark
    public String legacyLookup() {
        return this.legacy.onRequest(null, this.key());
    }

    @Benchmark
    public String serviceLookup() {
        return this.service.resolve(this.key(), null).asText();
    }

    @Benchmark
    public List<String> legacyLore() {
        List<String> lines = new ArrayList<>(LORE.size());
        for (String line : LORE) lines.add(this.legacy.setPlaceholders(null, line));
        return lines;
    }

    @Benchmark
    public List<String> serviceLore() {
        List<String> lines = new ArrayList<>(LORE.size());
        for (String line : LORE) lines.add(this.service.parse(line, null));
        return lines;
    }

    /**
     * The removed {@code LocalPlaceholder}, as it was after the longest-prefix fix, with its registry already filled.
     */
    private static final class Legacy {

        private final Pattern pattern = Pattern.compile("[%]zmenu_([^%]+)[%]");
        private final List<Entry> placeholders = new ArrayList<>();
        private volatile boolean hasPending;

        private void register(String startWith, BiFunction<OfflinePlayer, String, String> function) {
            this.placeholders.add(new Entry(startWith, function));
        }

        private void flush() {
            if (!this.hasPending) return;
            synchronized (this) {
                this.hasPending = false;
            }
        }

        private String setPlaceholders(OfflinePlayer player, String text) {
            if (text == null || !text.contains("%")) return text;
            this.flush();
            Matcher matcher = this.pattern.matcher(text);
            while (matcher.find()) {
                String found = matcher.group(0);
                String replace = this.onRequest(player, matcher.group(1));
                if (replace != null) text = text.replace(found, replace);
            }
            return text;
        }

        private String onRequest(OfflinePlayer player, String key) {
            this.flush();
            List<Entry> copy;
            synchronized (this) {
                copy = List.copyOf(this.placeholders);
            }
            Entry best = null;
            for (Entry entry : copy) {
                if (key.startsWith(entry.startWith) && (best == null || entry.startWith.length() > best.startWith.length())) best = entry;
            }
            return best == null ? null : best.function.apply(player, key.substring(best.startWith.length()));
        }

        private record Entry(String startWith, BiFunction<OfflinePlayer, String, String> function) {
        }
    }
}
