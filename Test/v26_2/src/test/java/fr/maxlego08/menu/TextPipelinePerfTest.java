package fr.maxlego08.menu;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.scheduler.PaperMenuScheduler;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mesure de bout en bout du pipeline texte de zMenu (construction d'items, ouverture de menu, refresh, action message),
 * sur un serveur MockBukkit. Version pour l'API 1.2.0.0 (PR #284) : mêmes scénarios, mêmes fichiers YAML et mêmes
 * mesures que {@code Test/v26_2/.../perf/TextPipelinePerfTest.java} de {@code develop}, seuls les appels à l'API changent
 * ({@code Menu}, {@code MenuItem}, {@code MenuView}, {@code MenuContext}). {@code Test/perf-compare.ps1 -PrNumber 284}
 * copie ce fichier dans le worktree de la PR.
 *
 * <p>Désactivé par défaut. Lancement : {@code ZMENU_PERF=true gradlew :Test:v26_2:test --tests "*TextPipelinePerfTest"},
 * ou le script {@code Test/perf-compare.ps1} qui lance les deux branches et génère le rapport comparatif.</p>
 *
 * <p>Variables d'environnement : {@code ZMENU_PERF_LABEL} (nom du jeu de résultats), {@code ZMENU_PERF_OUT} (dossier de
 * sortie du JSON), {@code ZMENU_PERF_ROUNDS} (nombre de mesures par scénario, 15 par défaut).</p>
 *
 * <p>PlaceholderAPI n'est pas chargé : les placeholders {@code %zmenu_...%} sont résolus par zMenu lui-même sur les deux
 * branches. Le coût propre à PlaceholderAPI n'est donc pas mesuré ici.</p>
 */
@EnabledIfEnvironmentVariable(named = "ZMENU_PERF", matches = "true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TextPipelinePerfTest {

    private static final String NAME = "&6&lShop &8» &e%item% &7(%player%)";
    private static final List<String> LORE = List.of(
            "&7Price: &a%price%$",
            "&7Stock: &f%stock%",
            "&7Online counter: &b%zmenu_global_placeholders_counter%",
            "",
            "&8» &7Click to buy &#ffaa00now",
            "<gradient:#ff5555:#55ff55>Limited offer</gradient>");
    private static final List<String> STATIC_LORE = List.of(
            "&7Price: &a100$",
            "&7Stock: &f42",
            "&7Seller: &bNotch",
            "",
            "&8» &7Click to buy &#ffaa00now",
            "<gradient:#ff5555:#55ff55>Limited offer</gradient>");

    private static final int PLAYERS = 20;
    private static final int ROUNDS = Integer.parseInt(env("ZMENU_PERF_ROUNDS", "15"));
    private static final int WARMUP_ROUNDS = Math.max(5, ROUNDS / 2);

    private static final List<Result> RESULTS = new ArrayList<>();
    private static final com.sun.management.ThreadMXBean THREADS = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private static ServerMock server;
    private static ZMenuPlugin plugin;
    private static File folder;
    private static long counter;

    @BeforeAll
    static void init() throws IOException {
        server = MockBukkit.mock();
        server.addSimpleWorld("world");
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
        folder = new File(plugin.getDataFolder(), "perf");
        Files.createDirectories(folder.toPath());
        mutableGlobalPlaceholders();
        cancellableScheduler();
        plugin.getGlobalPlaceholders().put("counter", 0);
        THREADS.setThreadAllocatedMemoryEnabled(true);
    }

    @AfterAll
    static void tearDown() throws IOException {
        writeResults();
        MockBukkit.unmock();
    }

    /**
     * En 1.2, {@code getGlobalPlaceholders()} est une map non modifiable, remplacée en entier au reload. Le test change
     * {@code counter} à chaque tick comme sur {@code develop} : on remplace donc la map par une map modifiable, ce qui
     * garde la même lecture ({@code %zmenu_global_placeholders_counter%} lit la map à chaque rendu).
     */
    private static void mutableGlobalPlaceholders() {
        try {
            java.lang.reflect.Field field = ZMenuPlugin.class.getDeclaredField("globalPlaceholders");
            field.setAccessible(true);
            field.set(plugin, new java.util.concurrent.ConcurrentHashMap<>(plugin.getGlobalPlaceholders()));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /**
     * MockBukkit 26.2 n'implémente pas {@code ScheduledTask#cancel()} des schedulers de Paper, que zMenu 1.2 utilise à la
     * place de FoliaLib : la fermeture d'un menu à refresh lève {@code UnimplementedOperationException} (les tests de la
     * PR l'ignorent aussi). On remplace le scheduler de zMenu par {@link CancellableScheduler}, dont les tâches annulées
     * ne font plus rien. Coût ajouté : un test de booléen par exécution de tâche.
     */
    private static void cancellableScheduler() {
        try {
            java.lang.reflect.Field field = ZMenuPlugin.class.getDeclaredField("scheduler");
            field.setAccessible(true);
            field.set(plugin, new CancellableScheduler(plugin));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test
    @Order(1)
    void itemBuildStatic() throws Exception {
        MenuItem item = loadItem(itemYaml("&6&lShop &8» &eDiamond Sword", STATIC_LORE));
        PlayerMock player = server.addPlayer();
        measure("item.build.static", "Construire un item sans placeholder (nom + 6 lignes de lore, couleurs legacy, hex, gradient), sans cache", 500,
                () -> item.build(player, false));
    }

    @Test
    @Order(2)
    void itemBuildPlaceholders() throws Exception {
        MenuItem item = loadItem(itemYaml(NAME, LORE));
        List<PlayerMock> players = players(PLAYERS);
        Placeholders[] placeholders = new Placeholders[players.size()];
        for (int i = 0; i < placeholders.length; i++) {
            placeholders[i] = new Placeholders();
            placeholders[i].register("item", "Diamond Sword");
            placeholders[i].register("price", String.valueOf(100 + i));
            placeholders[i].register("stock", String.valueOf(i));
        }
        int[] next = {0};
        measure("item.build.placeholders", "Construire un item avec placeholders (%player%, placeholders locaux, %zmenu_...%) pour 20 joueurs à tour de rôle, sans cache", 500,
                () -> {
                    int i = next[0];
                    next[0] = i + 1 == players.size() ? 0 : i + 1;
                    item.build(players.get(i), false, placeholders[i]);
                });
    }

    @Test
    @Order(3)
    void menuOpen() throws Exception {
        Menu inventory = loadInventory("perf_open", menuYaml(false, 1000));
        PlayerMock player = server.addPlayer();
        measure("menu.open", "Ouvrir un menu de 54 slots (45 items avec placeholders + titre avec placeholders), puis le fermer", 20,
                () -> {
                    open(player, inventory);
                    server.getScheduler().performTicks(1);
                    close(player);
                });
        open(player, inventory);
        server.getScheduler().performTicks(1);
        assertTrue(holder(player) instanceof MenuView, "le menu doit être ouvert pendant la mesure");
        close(player);
    }

    @Test
    @Order(4)
    void menuRefreshStatic() throws Exception {
        refresh("menu.refresh.unchanged", "Un tick serveur avec 20 joueurs sur un menu de 45 items en update: true, valeurs inchangées", false);
    }

    @Test
    @Order(5)
    void menuRefreshChanging() throws Exception {
        refresh("menu.refresh.changing", "Un tick serveur avec 20 joueurs sur un menu de 45 items en update: true, une valeur change à chaque tick", true);
    }

    @Test
    @Order(6)
    void messageAction() throws Exception {
        Menu inventory = loadInventory("perf_action", menuYaml(false, 1000));
        PlayerMock player = server.addPlayer();
        open(player, inventory);
        server.getScheduler().performTicks(1);
        MenuView engine = (MenuView) holder(player);
        assertNotNull(engine);

        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString("""
                actions:
                  - type: message
                    messages:
                      - "&8» &7Hello &e%player%&7, you bought &a%item% &7for &6%price%$"
                      - "<gradient:#ff5555:#55ff55>Thank you!</gradient> &7Counter: &b%zmenu_global_placeholders_counter%"
                      - "&7Stock left: &f%stock%"
                """);
        List<Action> actions = plugin.getButtonManager().loadActions(configuration, "actions", new File(folder, "actions.yml"));
        assertTrue(!actions.isEmpty(), "l'action message doit être chargée");
        for (Action action : actions) {
            action.preExecute(context(player, inventory, engine, new Placeholders()));
        }
        server.getScheduler().performTicks(1);
        assertNotNull(player.nextComponentMessage(), "l'action message doit envoyer un message au joueur");
        drain(player);

        measure("action.message", "Exécuter une action message de 3 lignes avec placeholders", 200,
                () -> {
                    Placeholders placeholders = new Placeholders();
                    placeholders.register("item", "Diamond Sword");
                    placeholders.register("price", "100");
                    placeholders.register("stock", "7");
                    MenuContext context = context(player, inventory, engine, placeholders);
                    for (Action action : actions) {
                        action.preExecute(context);
                    }
                },
                () -> drain(player));
        close(player);
    }

    private void refresh(String id, String description, boolean changing) throws Exception {
        Menu inventory = loadInventory("perf_refresh_" + (changing ? "changing" : "static"), menuYaml(true, 50));
        List<PlayerMock> players = players(PLAYERS);
        for (PlayerMock player : players) {
            open(player, inventory);
        }
        server.getScheduler().performTicks(2);
        for (PlayerMock player : players) {
            assertTrue(holder(player) instanceof MenuView, "chaque joueur doit avoir le menu ouvert");
        }

        measure(id, description, 10, () -> {
            if (changing) {
                plugin.getGlobalPlaceholders().put("counter", ++counter);
            }
            server.getScheduler().performTicks(1);
        });

        for (PlayerMock player : players) {
            close(player);
        }
        server.getScheduler().performTicks(1);
    }

    private static List<PlayerMock> players(int count) {
        List<PlayerMock> players = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            players.add(server.addPlayer());
        }
        return players;
    }

    /**
     * MockBukkit ne donne pas d'inventaire du haut à un joueur sans menu ouvert, ce que zMenu lit à l'ouverture
     * ({@code isAlreadyOpen}). On ouvre donc un coffre vide juste avant, comme le ferait un serveur réel.
     */
    private static void open(PlayerMock player, Menu inventory) {
        player.openInventory(server.createInventory(null, 9));
        plugin.getInventoryManager().open(player, inventory);
    }

    /**
     * Le contexte d'un clic sur un bouton du menu ouvert : c'est ce que zMenu donne aux actions des boutons.
     */
    private static MenuContext context(PlayerMock player, Menu menu, MenuView view, Placeholders placeholders) {
        return MenuContext.builder(player, plugin).menu(menu).view(view)
                .history(plugin.getInventoryManager().session(player).history())
                .placeholders(placeholders).trigger(MenuTrigger.CLICK).build();
    }

    /**
     * Ferme le menu puis rouvre un coffre vide : les tâches de fermeture de zMenu, planifiées au tick suivant, lisent
     * l'inventaire du haut que MockBukkit laisserait sinon à null.
     */
    private static void close(PlayerMock player) {
        player.closeInventory();
        player.openInventory(server.createInventory(null, 9));
    }

    private static Object holder(PlayerMock player) {
        org.bukkit.inventory.Inventory top = player.getOpenInventory().getTopInventory();
        return top == null ? null : top.getHolder();
    }

    private static void drain(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
        }
    }

    private static String itemYaml(String name, List<String> lore) {
        StringBuilder builder = new StringBuilder("item:\n  material: DIAMOND_SWORD\n  name: ").append(quote(name)).append("\n  lore:\n");
        for (String line : lore) {
            builder.append("    - ").append(quote(line)).append('\n');
        }
        return builder.toString();
    }

    private static String menuYaml(boolean update, int updateInterval) {
        StringBuilder builder = new StringBuilder();
        builder.append("size: 54\n");
        builder.append("name: ").append(quote("&8Shop &7- &e%player% &7(&b%zmenu_global_placeholders_counter%&7)")).append('\n');
        builder.append("update-interval: ").append(updateInterval).append('\n');
        builder.append("items:\n");
        builder.append("  product:\n");
        builder.append("    slots:\n      - 0-44\n");
        if (update) {
            builder.append("    update: true\n");
        }
        builder.append("    item:\n      material: DIAMOND_SWORD\n");
        builder.append("      name: ").append(quote("&6&lShop &8» &eSlot %slot% &7(%player%)")).append('\n');
        builder.append("      lore:\n");
        for (String line : LORE) {
            builder.append("        - ").append(quote(line.replace("%item%", "Diamond Sword").replace("%price%", "100").replace("%stock%", "42"))).append('\n');
        }
        builder.append("  border:\n");
        builder.append("    slots:\n      - 45-53\n");
        builder.append("    item:\n      material: GRAY_STAINED_GLASS_PANE\n      name: ").append(quote("&7")).append('\n');
        return builder.toString();
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static MenuItem loadItem(String yaml) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        return plugin.getItemStackService().load(configuration, "item.", new File(folder, "item.yml"));
    }

    private static Menu loadInventory(String name, String yaml) throws Exception {
        File file = new File(folder, name + ".yml");
        Files.writeString(file.toPath(), yaml, StandardCharsets.UTF_8);
        Menu inventory = plugin.getInventoryManager().loadInventory(plugin, file);
        assertNotNull(inventory, "l'inventaire " + name + " doit se charger");
        return inventory;
    }

    private static void measure(String id, String description, int opsPerRound, Runnable operation) {
        measure(id, description, opsPerRound, operation, () -> {
        });
    }

    /**
     * Lance {@code WARMUP_ROUNDS} tours de chauffe (JIT), puis {@code ROUNDS} tours mesurés de {@code opsPerRound}
     * opérations. Chaque tour donne un temps moyen et une allocation moyenne par opération ; on garde la médiane, le
     * minimum et le p90 sur les tours. {@code afterRound} tourne hors mesure.
     */
    private static void measure(String id, String description, int opsPerRound, Runnable operation, Runnable afterRound) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            for (int op = 0; op < opsPerRound; op++) {
                operation.run();
            }
            afterRound.run();
        }
        System.gc();

        double[] nanos = new double[ROUNDS];
        double[] bytes = new double[ROUNDS];
        long thread = Thread.currentThread().getId();
        for (int round = 0; round < ROUNDS; round++) {
            long allocatedBefore = THREADS.getThreadAllocatedBytes(thread);
            long start = System.nanoTime();
            for (int op = 0; op < opsPerRound; op++) {
                operation.run();
            }
            long elapsed = System.nanoTime() - start;
            long allocated = THREADS.getThreadAllocatedBytes(thread) - allocatedBefore;
            nanos[round] = (double) elapsed / opsPerRound;
            bytes[round] = (double) allocated / opsPerRound;
            afterRound.run();
        }

        Result result = new Result(id, description, opsPerRound, nanos, bytes);
        RESULTS.add(result);
        System.out.printf("[perf] %-26s médiane %12.0f ns/op  (min %12.0f, p90 %12.0f)  %12.0f octets/op%n",
                id, result.median(nanos), result.min(nanos), result.p90(nanos), result.median(bytes));
    }

    /**
     * Le scheduler de zMenu, avec des tâches qu'on peut annuler sur MockBukkit : l'annulation pose un drapeau que la
     * tâche lit avant de s'exécuter, puis tente l'annulation réelle (ignorée si MockBukkit ne la gère pas).
     */
    private static final class CancellableScheduler extends PaperMenuScheduler {

        private CancellableScheduler(Plugin plugin) {
            super(plugin);
        }

        private static final class Handle implements MenuTask {
            private volatile boolean cancelled;
            private volatile MenuTask real;

            @Override
            public void cancel() {
                this.cancelled = true;
                MenuTask task = this.real;
                if (task == null) return;
                try {
                    task.cancel();
                } catch (RuntimeException exception) {
                    if (!exception.getClass().getSimpleName().equals("UnimplementedOperationException")) throw exception;
                }
            }

            @Override
            public boolean isCancelled() {
                return this.cancelled;
            }

            private Handle attach(MenuTask task) {
                this.real = task;
                return this;
            }

            private Runnable wrap(Runnable task) {
                return () -> {
                    if (!this.cancelled) task.run();
                };
            }

            private Consumer<MenuTask> wrap(Consumer<MenuTask> task) {
                return ignored -> {
                    if (!this.cancelled) task.accept(this);
                };
            }
        }

        @Override
        public void run(@NotNull Consumer<MenuTask> task) {
            Handle handle = new Handle();
            super.run(handle.wrap(task));
        }

        @Override
        public void runNextTick(@NotNull Consumer<MenuTask> task) {
            Handle handle = new Handle();
            super.runNextTick(handle.wrap(task));
        }

        @Override
        public MenuTask runLater(@NotNull Runnable task, long delay) {
            Handle handle = new Handle();
            return handle.attach(super.runLater(handle.wrap(task), delay));
        }

        @Override
        public MenuTask runLater(@NotNull Consumer<MenuTask> task, long delay) {
            Handle handle = new Handle();
            return handle.attach(super.runLater(handle.wrap(task), delay));
        }

        @Override
        public MenuTask runTimer(@NotNull Runnable task, long delay, long period) {
            Handle handle = new Handle();
            return handle.attach(super.runTimer(handle.wrap(task), delay, period));
        }

        @Override
        public void runAsync(@NotNull Consumer<MenuTask> task) {
            Handle handle = new Handle();
            super.runAsync(handle.wrap(task));
        }

        @Override
        public MenuTask runLaterAsync(@NotNull Runnable task, long delay, @NotNull TimeUnit unit) {
            Handle handle = new Handle();
            return handle.attach(super.runLaterAsync(handle.wrap(task), delay, unit));
        }

        @Override
        public MenuTask runTimerAsync(@NotNull Runnable task, long delay, long period, @NotNull TimeUnit unit) {
            Handle handle = new Handle();
            return handle.attach(super.runTimerAsync(handle.wrap(task), delay, period, unit));
        }

        @Override
        public void runAtEntity(@NotNull Entity entity, @NotNull Consumer<MenuTask> task) {
            Handle handle = new Handle();
            super.runAtEntity(entity, handle.wrap(task));
        }

        @Override
        public MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Runnable task, long delay) {
            Handle handle = new Handle();
            return handle.attach(super.runAtEntityLater(entity, handle.wrap(task), delay));
        }

        @Override
        public MenuTask runAtEntityLater(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay) {
            Handle handle = new Handle();
            return handle.attach(super.runAtEntityLater(entity, handle.wrap(task), delay));
        }

        @Override
        public MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Runnable task, long delay, long period) {
            Handle handle = new Handle();
            return handle.attach(super.runAtEntityTimer(entity, handle.wrap(task), delay, period));
        }

        @Override
        public MenuTask runAtEntityTimer(@NotNull Entity entity, @NotNull Consumer<MenuTask> task, long delay, long period) {
            Handle handle = new Handle();
            return handle.attach(super.runAtEntityTimer(entity, handle.wrap(task), delay, period));
        }

        @Override
        public void runAtLocation(@NotNull Location location, @NotNull Consumer<MenuTask> task) {
            Handle handle = new Handle();
            super.runAtLocation(location, handle.wrap(task));
        }

        @Override
        public MenuTask runAtLocationLater(@NotNull Location location, @NotNull Runnable task, long delay) {
            Handle handle = new Handle();
            return handle.attach(super.runAtLocationLater(location, handle.wrap(task), delay));
        }
    }

    private record Result(String id, String description, int opsPerRound, double[] nanos, double[] bytes) {

        double median(double[] values) {
            double[] sorted = values.clone();
            Arrays.sort(sorted);
            int middle = sorted.length / 2;
            return sorted.length % 2 == 0 ? (sorted[middle - 1] + sorted[middle]) / 2 : sorted[middle];
        }

        double min(double[] values) {
            return Arrays.stream(values).min().orElse(0);
        }

        double p90(double[] values) {
            double[] sorted = values.clone();
            Arrays.sort(sorted);
            return sorted[Math.min(sorted.length - 1, (int) Math.ceil(sorted.length * 0.9) - 1)];
        }

        String json() {
            return String.format(java.util.Locale.ROOT,
                    "{\"id\":\"%s\",\"description\":\"%s\",\"opsPerRound\":%d,\"rounds\":%d,"
                            + "\"nsMedian\":%.1f,\"nsMin\":%.1f,\"nsP90\":%.1f,\"bytesMedian\":%.1f,\"nsRounds\":%s,\"bytesRounds\":%s}",
                    id, description.replace("\"", "\\\""), opsPerRound, nanos.length,
                    median(nanos), min(nanos), p90(nanos), median(bytes), array(nanos), array(bytes));
        }

        private static String array(double[] values) {
            StringBuilder builder = new StringBuilder("[");
            for (int i = 0; i < values.length; i++) {
                if (i > 0) builder.append(',');
                builder.append(String.format(java.util.Locale.ROOT, "%.1f", values[i]));
            }
            return builder.append(']').toString();
        }
    }

    private static void writeResults() throws IOException {
        if (RESULTS.isEmpty()) return;
        String label = env("ZMENU_PERF_LABEL", "run");
        Path out = Path.of(env("ZMENU_PERF_OUT", "build/perf"));
        Files.createDirectories(out);

        StringBuilder json = new StringBuilder();
        json.append("{\n  \"label\": \"").append(label).append("\",\n");
        json.append("  \"java\": \"").append(System.getProperty("java.version")).append("\",\n");
        json.append("  \"rounds\": ").append(ROUNDS).append(",\n");
        json.append("  \"warmupRounds\": ").append(WARMUP_ROUNDS).append(",\n");
        json.append("  \"scenarios\": [\n");
        for (int i = 0; i < RESULTS.size(); i++) {
            json.append("    ").append(RESULTS.get(i).json()).append(i + 1 < RESULTS.size() ? ",\n" : "\n");
        }
        json.append("  ]\n}\n");
        Path file = out.resolve(label + ".json");
        Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        System.out.println("[perf] résultats écrits dans " + file.toAbsolutePath());
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
