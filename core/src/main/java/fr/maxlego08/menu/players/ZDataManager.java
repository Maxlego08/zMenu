package fr.maxlego08.menu.players;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.block.implementation.Section;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.common.utils.builder.TimerBuilder;
import fr.maxlego08.menu.variables.ZVariableService;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.utils.VersionedYamlFile;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Player data, the {@link VariableScope#PLAYER} variables of the {@link ZVariableService}.
 *
 * <p>A player's values are read before they join and kept while they are online; an offline
 * player is read when looked up and kept for a few minutes. See {@link ZVariableService}.</p>
 */
public class ZDataManager implements DataManager {

    private final ZMenuPlugin plugin;
    private volatile Map<String, String> defaultValues = Map.of();
    private final Object toggleLock = new Object();

    public ZDataManager(ZMenuPlugin plugin) {
        super();
        this.plugin = plugin;
    }

    private ZVariableService variables() {
        return this.plugin.getVariableService();
    }

    @Override
    public @NonNull Optional<PlayerData> getPlayer(@NonNull UUID uniqueId) {
        if (!this.variables().isLoaded(VariableScope.PLAYER, uniqueId.toString())) return Optional.empty();
        return Optional.of(new ZPlayerData(this.variables(), uniqueId));
    }

    @Override
    public @NonNull PlayerData getOrCreate(@NonNull UUID uniqueId) {
        return new ZPlayerData(this.variables(), uniqueId);
    }

    @Override
    public void addData(@NonNull UUID uniqueId, @NonNull Data data) {
        this.getOrCreate(uniqueId).addData(data);
    }

    /**
     * Reads the values of a player from the database, unless they are already in memory.
     */
    @Override
    public @NonNull CompletableFuture<PlayerData> loadPlayer(@NonNull UUID uniqueId) {
        return this.variables().load(VariableScope.PLAYER, uniqueId.toString()).thenApply(variables -> new ZPlayerData(this.variables(), uniqueId));
    }

    @Override
    public @NonNull Optional<Data> getData(@NonNull UUID uniqueId, @NonNull String key) {
        return this.variables().getCached(VariableRef.player(uniqueId, key)).map(ZPlayerData::toData);
    }

    @Override
    public boolean isInMemory(@NotNull VariableRef ref) {
        if (this.variables().isLoaded(ref.scope(), ref.owner())) return true;
        this.variables().load(ref.scope(), ref.owner());
        return false;
    }

    @Override
    public @NotNull Optional<String> findValue(@NotNull VariableRef ref) {
        return this.variables().getCached(ref).map(Variable::text).or(() -> Optional.ofNullable(this.defaultValues.get(ref.name())));
    }

    @Override
    public void toggle(@NotNull VariableRef ref, long seconds) {
        this.variables().get(ref).thenAccept(loaded -> {
            synchronized (this.toggleLock) {
                Optional<Variable> variable = this.variables().getCached(ref);
                String current = variable.map(Variable::text).orElseGet(() -> this.defaultValues.getOrDefault(ref.name(), "false"));
                boolean enabled = current.equalsIgnoreCase("true");
                if (!enabled && !current.equalsIgnoreCase("false")) {
                    Logger.info("Unable to toggle the data " + ref.name() + ": its value is " + current + ", not true or false", Logger.LogType.ERROR);
                    return;
                }
                long expiresAt = seconds > 0 ? ZVariableService.expiresAfterSeconds(seconds) : variable.map(Variable::expiresAt).orElse(0L);
                this.variables().set(ref, String.valueOf(!enabled), expiresAt);
            }
        });
    }

    public List<String> getKeys(String[] args) {
        if (args.length != 4) {
            return new ArrayList<>();
        }
        try {
            OfflinePlayer offlinePlayer = OfflinePlayerCache.get(args[2]);
            return this.getKeys(offlinePlayer.getUniqueId());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /**
     * The keys of a player in memory. An offline player who is not is read in the background, so
     * the keys show up on the next suggestion.
     */
    @Override
    public List<String> getKeys(@NotNull UUID playerId) {
        String owner = playerId.toString();
        if (!this.variables().isLoaded(VariableScope.PLAYER, owner)) {
            this.loadPlayer(playerId);
            return new ArrayList<>();
        }

        List<String> keys = new ArrayList<>();
        for (Variable variable : this.variables().getCachedAll(VariableScope.PLAYER, owner)) {
            keys.add(variable.ref().name());
        }
        return keys;
    }

    @Override
    public void clearAll() {
        this.variables().deleteScope(VariableScope.PLAYER);
    }

    @Override
    public void clearPlayer(@NonNull UUID uniqueId) {
        this.variables().deleteOwner(VariableScope.PLAYER, uniqueId.toString());
    }

    @Override
    public void loadDefaultValues() {
        File file = new File(this.plugin.getDataFolder(), "default_values.yml");
        YamlDocument configuration;
        try {
            configuration = VersionedYamlFile.open(file, () -> this.plugin.getResource("default_values.yml"), this.plugin.getLogger(), Set.of(), true, Map.of());
        } catch (Exception exception) {
            Logger.error(exception);
            return;
        }
        Section configurationSection = configuration.getSection("values");
        if (configurationSection == null) return;

        Map<String, String> values = new HashMap<>();
        configurationSection.getRoutesAsStrings(false).forEach(key -> values.put(key, configuration.getString("values." + key)));
        this.defaultValues = Collections.unmodifiableMap(values);
    }

    /**
     * Nothing to do: the variable service reads the players already online when it starts, and
     * the others when they join or are looked up.
     */
    @Override
    public void loadPlayers() {
    }

    @Override
    public @NonNull List<String> getKeys() {
        Set<String> strings = new HashSet<>(this.defaultValues.keySet());
        strings.addAll(this.variables().names(VariableScope.PLAYER));
        return new ArrayList<>(strings);
    }

    @Override
    public void clearKey(@NonNull String key) {
        this.variables().deleteName(VariableScope.PLAYER, key);
    }

    /**
     * The variable of a placeholder, or empty when its owner is not in memory yet. An owner who is
     * not is read in the background, so the placeholder shows the real value on its next update.
     */
    private Optional<Variable> placeholderVariable(VariableScope scope, OfflinePlayer offlinePlayer, String key) {
        ZVariableService variables = this.variables();
        String owner = variables.ownerOf(scope, offlinePlayer == null ? null : offlinePlayer.getUniqueId());
        if (!variables.isLoaded(scope, owner)) {
            variables.load(scope, owner);
            return Optional.empty();
        }
        return variables.getCached(new VariableRef(scope, owner, key));
    }

    /**
     * Creates {@code <scope>_key_exist_}, {@code <scope>_value_}, {@code <scope>_expire_format_},
     * {@code <scope>_expire_} and {@code <scope>_is_expired_} for the player, server and global
     * scopes, such as {@code %zmenu_global_value_event_started%}.
     */
    public List<ZMenuPlaceholder> placeholders() {
        List<ZMenuPlaceholder> placeholders = new ArrayList<>();
        for (VariableScope scope : VariableScope.values()) {
            String prefix = scope.id() + "_";

            placeholders.add(ZMenuPlaceholder.prefix(prefix + "key_exist_").text(context -> {
                if (scope == VariableScope.PLAYER && context.player() == null) return "false";
                return String.valueOf(this.placeholderVariable(scope, context.player(), context.argument()).isPresent());
            }));

            placeholders.add(ZMenuPlaceholder.prefix(prefix + "value_")
                    .text(context -> this.handlePlaceholder(scope, context.player(), context.argument(), Variable::text)));

            placeholders.add(ZMenuPlaceholder.prefix(prefix + "expire_format_")
                    .text(context -> this.handlePlaceholder(scope, context.player(), context.argument(), variable -> {
                        if (variable.expiresAt() <= 0) {
                            return MessageUtils.text(Message.PLACEHOLDER_NEVER);
                        }

                        long seconds = Math.abs(System.currentTimeMillis() - variable.expiresAt()) / 1000;
                        return TimerBuilder.getStringTime(seconds);
                    })));

            placeholders.add(ZMenuPlaceholder.prefix(prefix + "expire_")
                    .text(context -> this.handlePlaceholder(scope, context.player(), context.argument(), variable -> String.valueOf(variable.expiresAt()))));

            placeholders.add(ZMenuPlaceholder.prefix(prefix + "is_expired_").text(context -> {
                if (scope == VariableScope.PLAYER && context.player() == null) return "true";
                return String.valueOf(this.placeholderVariable(scope, context.player(), context.argument()).isEmpty());
            }));
        }
        return placeholders;
    }

    private String handlePlaceholder(VariableScope scope, OfflinePlayer offlinePlayer, String key, Function<Variable, String> consumer) {
        if (scope == VariableScope.PLAYER && offlinePlayer == null) return this.getDefaultKey(key);
        return this.placeholderVariable(scope, offlinePlayer, key).map(consumer).orElseGet(() -> this.getDefaultKey(key));
    }

    private String getDefaultKey(String key) {
        Map<String, String> values = this.defaultValues;
        return values.containsKey(key) ? values.get(key) : "Key '" + key + "' doesn't exist for this player";
    }

    @Override
    public void convertOldDatas(@NonNull CommandSender sender) {
        var variables = this.plugin.getVariableService();
        try {
            var datas = PlayerDataLoader.loadPlayerData(this.plugin.getDataFolder() + "/players.json");
            datas.forEach((uuid, playerData) -> playerData.forEach(data -> {
                Object value = data.getValue();
                variables.set(VariableRef.player(uuid, data.getKey()), value == null ? "" : value.toString(), data.getExpiredAt());
            }));
            Logger.info("Loaded " + datas.size() + " players.", Logger.LogType.SUCCESS);
        } catch (IOException exception) {
            Logger.error(exception);
        }
    }
}
