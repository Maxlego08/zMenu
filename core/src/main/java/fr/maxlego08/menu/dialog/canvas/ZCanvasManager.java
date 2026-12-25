package fr.maxlego08.menu.dialog.canvas;
import fr.maxlego08.menu.api.version.MinecraftVersion;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.dialog.button.body.DialogCanvasBody;
import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.canvas.*;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryManager;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.registry.AutoRegistrar;
import fr.maxlego08.menu.dialog.canvas.check.CanvasChecker;
import fr.maxlego08.menu.dialog.canvas.element.*;
import fr.maxlego08.menu.dialog.canvas.glyph.MinecraftGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.glyph.MaterialGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.glyph.MinecraftItemGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.icon.PackVersionAssets;
import fr.maxlego08.menu.dialog.canvas.icon.RealItemModels;
import fr.maxlego08.menu.dialog.canvas.glyph.PanelGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.glyph.ProgressGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.glyph.ZMenuGlyphProvider;
import fr.maxlego08.menu.dialog.canvas.layout.LayoutEngine;
import fr.maxlego08.menu.dialog.canvas.pack.*;
import fr.maxlego08.menu.dialog.canvas.state.CanvasStateActions;
import fr.maxlego08.menu.dialog.canvas.state.ZCanvasStateService;
import fr.maxlego08.menu.dialog.canvas.target.NoneCanvasPackTarget;
import fr.maxlego08.menu.dialog.canvas.target.StandaloneCanvasPackTarget;
import fr.maxlego08.menu.dialog.canvas.text.TextFonts;
import fr.maxlego08.menu.dialog.canvas.text.VanillaTextFont;
import fr.maxlego08.menu.dialog.canvas.vanilla.VanillaAssets;
import fr.maxlego08.menu.dialog.canvas.vanilla.VanillaAssetsSet;
import fr.maxlego08.menu.dialog.canvas.widget.WidgetLoaders;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.event.CanvasClickEvent;
import fr.maxlego08.menu.api.event.CanvasStateChangeEvent;
import fr.maxlego08.menu.dialog.click.DialogClicks;
import fr.maxlego08.menu.dialog.handler.Interactions;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * Draws dialog canvases and generates the resource pack they need.
 * <p>
 * The pack is generated from the canvases of the loaded dialogs: when dialogs are loaded, when the
 * vanilla assets finish downloading, and when a pack plugin builds its own pack and imports zMenu's files.
 */
public final class ZCanvasManager implements CanvasManager, Listener {

    private static final MinecraftVersion GEOMETRIC_CLICKS = MinecraftVersion.parse("1.21.11");
    private static final MinecraftVersion ITEM_TRANSFORMATIONS = MinecraftVersion.parse("26.1");
    private static final long STALE_PACK_STATUS_MILLIS = Duration.ofMinutes(5).toMillis();
    private static final UUID UNKNOWN_PACK = new UUID(0L, 0L);
    private static final Object DIALOG_NAME = new Object();

    private final MenuPlugin plugin;
    private final Path resourcePackFolder;
    private final VanillaAssetsSet vanillaAssetsSet;
    private final VanillaAssets vanillaAssets;
    private final TextFonts textFonts;
    private final CanvasPackGenerator generator;
    private final Object generationLock = new Object();
    private final Map<UUID, PackStatus> packStatus = new ConcurrentHashMap<>();
    private final ZCanvasStateService stateService = new ZCanvasStateService();
    private final Set<String> reportedMissing = ConcurrentHashMap.newKeySet();
    private final Map<String, Optional<ResolvedGlyph>> glyphs = new ConcurrentHashMap<>();
    private final AtomicBoolean downloadingVanillaAssets = new AtomicBoolean();
    private final GenerationQueue generations;
    private final DialogClicks clicks;

    private volatile CanvasLayout layout = CanvasLayout.EMPTY;
    private volatile ZGeneratedPack pack;
    private volatile Set<RealItemModels.RealItem> realItems = Set.of();
    private volatile CanvasSettings settings;
    private volatile String reportedTargetProblem;
    private volatile String rebuildAsked;
    private volatile Set<String> reportedRealItemFailures = Set.of();
    private volatile boolean sentByZMenu;
    private volatile Map<String, List<String>> problems = Map.of();
    private volatile Map<String, List<String>> loggedProblems = Map.of();
    private volatile boolean serverLoaded;

    public ZCanvasManager(@NotNull MenuPlugin plugin, @NotNull DialogClicks clicks) {
        this.plugin = plugin;
        this.clicks = clicks;
        this.resourcePackFolder = plugin.getDataFolder().toPath().resolve("resource-pack").toAbsolutePath().normalize();
        this.vanillaAssetsSet = new VanillaAssetsSet(plugin.getDataFolder().toPath().resolve("cache"), Bukkit.getMinecraftVersion());
        this.vanillaAssets = this.vanillaAssetsSet.server();
        this.textFonts = new TextFonts(new VanillaTextFont(this.vanillaAssets));
        this.generator = new CanvasPackGenerator(this.textFonts);
        this.settings = CanvasSettings.read(plugin.getConfig());
        this.generations = new GenerationQueue(task -> plugin.getScheduler().runAsync(scheduled -> task.run()), reason -> this.generate(reason, true),
                plugin::isEnabled);
    }

    /**
     * Registers the built-in glyph providers, targets and elements, then the providers and targets of the
     * plugin hooks, and starts downloading the vanilla assets if needed.
     */
    public void enable() {
        RegistryManager registries = this.registries();

        WritableRegistry<GlyphProvider> glyphProviderWritableRegistry = registries.writable(Registries.GLYPH_PROVIDER);

        IntSupplier markerAlpha = () -> this.settings.widthMarkerAlpha();
        glyphProviderWritableRegistry.register(this.plugin, new ZMenuGlyphProvider(this.resourcePackFolder, markerAlpha));
        glyphProviderWritableRegistry.register(this.plugin, new MinecraftGlyphProvider(this.vanillaAssets));
        glyphProviderWritableRegistry.register(this.plugin, new MinecraftItemGlyphProvider(this.vanillaAssets,
                () -> this.settings.itemIcons() == CanvasSettings.ItemIcons.MODEL));
        glyphProviderWritableRegistry.register(this.plugin, new MaterialGlyphProvider(key -> this.registries().registry(Registries.MATERIAL_LOADER).get(key),
                this::resolveGlyph));
        glyphProviderWritableRegistry.register(this.plugin, new PanelGlyphProvider(this.resourcePackFolder, markerAlpha));
        glyphProviderWritableRegistry.register(this.plugin, new ProgressGlyphProvider(this.resourcePackFolder, markerAlpha));

        WritableRegistry<CanvasPackTarget> canvasPackTargetWritableRegistry = registries.writable(Registries.CANVAS_PACK_TARGET);

        canvasPackTargetWritableRegistry.register(this.plugin, new NoneCanvasPackTarget());
        StandaloneCanvasPackTarget standalone = new StandaloneCanvasPackTarget(this.plugin, this);
        canvasPackTargetWritableRegistry.register(this.plugin, standalone);

        Bukkit.getPluginManager().registerEvents(standalone, this.plugin);

        WritableRegistry<CanvasElementLoader> canvasElementLoaderWritableRegistry = registries.writable(Registries.CANVAS_ELEMENT);

        canvasElementLoaderWritableRegistry.register(this.plugin, new ImageElementLoader());
        canvasElementLoaderWritableRegistry.register(this.plugin, new TextElementLoader());
        canvasElementLoaderWritableRegistry.register(this.plugin, new ButtonElementLoader());
        canvasElementLoaderWritableRegistry.register(this.plugin, new PanelElementLoader());
        canvasElementLoaderWritableRegistry.register(this.plugin, new ProgressElementLoader());
        canvasElementLoaderWritableRegistry.register(this.plugin, new LayoutElementLoader(LayoutEngine.Direction.ROW));
        canvasElementLoaderWritableRegistry.register(this.plugin, new LayoutElementLoader(LayoutEngine.Direction.COLUMN));
        canvasElementLoaderWritableRegistry.register(this.plugin, new ObjectElementLoaders.Head());
        canvasElementLoaderWritableRegistry.register(this.plugin, new ObjectElementLoaders.Sprite());
        canvasElementLoaderWritableRegistry.register(this.plugin, new ItemElementLoader());

        for (CanvasElementLoader loader : WidgetLoaders.loaders()) canvasElementLoaderWritableRegistry.register(this.plugin, loader);
        for (ActionLoader loader : CanvasStateActions.loaders(this.plugin)) {
            registries.writable(Registries.ACTION).register(this.plugin, loader, loader.aliases());
        }
        registries.writable(Registries.PLACEHOLDER).register(this.plugin, ZMenuPlaceholder.prefix("canvas_").withoutPlayer("").plain(context -> {
            String argument = context.argument();
            int separator = argument.lastIndexOf(':');
            if (separator <= 0) return "";
            String value = this.stateService.get(context.player().getUniqueId(), argument.substring(0, separator), argument.substring(separator + 1));
            return value == null ? "" : value;
        }));

        AutoRegistrar autoRegistrar = new AutoRegistrar(this.plugin, registries);
        autoRegistrar.registerZMenu(AutoRegistrar.GLYPH_PROVIDER);
        autoRegistrar.registerZMenu(AutoRegistrar.CANVAS_PACK_TARGET);

        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    /**
     * Starts downloading the vanilla assets when the canvases need them (the default font, a {@code minecraft:}
     * image or the focus outline shader) and they are not on disk yet, then generates the pack again.
     *
     * @param needed        True if the canvases of the loaded dialogs use the vanilla assets.
     * @param otherVersions The other client versions whose files the pack needs.
     */
    private void downloadVanillaAssets(boolean needed, @NotNull Collection<String> otherVersions) {
        if (!needed || !this.settings.downloadVanillaAssets()) return;
        List<String> versions = new ArrayList<>();
        versions.add(this.vanillaAssets.getVersion());
        otherVersions.stream().filter(version -> !versions.contains(version)).forEach(versions::add);
        if (this.vanillaAssetsSet.missing(versions).isEmpty()) return;
        if (!this.downloadingVanillaAssets.compareAndSet(false, true)) return;
        this.plugin.getScheduler().runAsync(task -> {
            try {
                if (this.vanillaAssetsSet.download(versions)) this.regenerate("the vanilla assets are ready");
            } finally {
                this.downloadingVanillaAssets.set(false);
            }
        });
    }

    private @NotNull RegistryManager registries() {
        return this.plugin.getInventoryManager().getRegistries();
    }

    @Override
    public @NotNull Optional<ResolvedGlyph> resolveGlyph(@NotNull String reference) {
        Optional<ResolvedGlyph> cached = this.glyphs.get(reference);
        if (cached != null) return cached;
        Optional<ResolvedGlyph> resolved = this.resolveUncached(reference);
        Optional<ResolvedGlyph> previous = this.glyphs.putIfAbsent(reference, resolved);
        return previous != null ? previous : resolved;
    }

    private @NotNull Optional<ResolvedGlyph> resolveUncached(@NotNull String configured) {
        String reference = this.settings.texturePath(configured);
        Optional<GlyphProvider> provider = this.providerFor(reference);
        if (provider.isEmpty()) return Optional.empty();
        int separator = reference.indexOf(':');
        String path = separator < 0 ? reference : reference.substring(separator + 1);
        try {
            return provider.get().resolve(path);
        } catch (RuntimeException | LinkageError exception) {
            Logger.info("The glyph " + reference + " cannot be resolved: " + exception, Logger.LogType.WARNING);
            return Optional.empty();
        }
    }

    private @NotNull Optional<GlyphProvider> providerFor(@NotNull String reference) {
        int separator = reference.indexOf(':');
        String name = separator < 0 ? ZMenuKeys.NAMESPACE : reference.substring(0, separator);
        return this.registries().registry(Registries.GLYPH_PROVIDER).get(ZMenuKeys.parse(name)).filter(GlyphProvider::isAvailable);
    }

    @Override
    public @NotNull CanvasBuilder newCanvas(int width, int height) {
        return new ZCanvasBuilder(width, height, this.layout, this.textFonts, this::reportMissing);
    }

    @Override
    public boolean drawsRealItems(@NotNull Player player) {
        return !this.plugin.getClientVersionManager().getClientVersion(player).isBefore(ITEM_TRANSFORMATIONS);
    }

    @Override
    public @NotNull CanvasBuilder newCanvas(int width, int height, @NotNull Player viewer) {
        boolean rowClicks = this.plugin.getClientVersionManager().getClientVersion(viewer).isBefore(GEOMETRIC_CLICKS);
        return new ZCanvasBuilder(width, height, this.layout, this.textFonts, this::reportMissing, rowClicks);
    }

    @Override
    public @NotNull ClickEvent callback(@NotNull Player viewer, @NotNull Consumer<Player> action) {
        return this.clicks.add(viewer.getUniqueId(), (player, view) -> action.accept(player), DialogClicks.UNLIMITED_USES,
                this.settings.clickLifetimeSeconds() * 1000L);
    }

    @Override
    public @NotNull ClickEvent click(@NotNull CanvasRenderContext context, @NotNull String element, @NotNull Predicate<Player> actions) {
        DialogInventory dialog = context.dialog();
        String list = context.scope().list().orElse(null);
        CanvasEntry entry = context.scope().entry().orElse(null);
        return this.callback(context.player(), clicker -> {
            if (dialog == null || !(this.plugin.getDialogManager() instanceof ZDialogManager dialogs)) {
                actions.test(clicker);
                return;
            }
            Interactions.Click click = new Interactions.Click(dialogs.origin(clicker, dialog), element, list, entry);
            CanvasClickEvent event = new CanvasClickEvent(click);
            event.call();
            if (event.isCancelled()) return;
            dialogs.getHandlerRegistry().click(click);
            boolean refresh = !click.isCancelled() && actions.test(clicker);
            if (refresh || click.isRefreshRequested()) this.reopen(clicker, click.dialogName());
        });
    }

    @Override
    public boolean hasClickHandlers(@NotNull CanvasRenderContext context, @NotNull String element) {
        DialogInventory dialog = context.dialog();
        if (dialog == null || !(this.plugin.getDialogManager() instanceof ZDialogManager dialogs)) return false;
        String name = context.scope().cached(DIALOG_NAME, () -> dialogs.name(dialog));
        return dialogs.getHandlerRegistry().hasClick(name, element);
    }

    @Override
    public boolean change(@NotNull Player player, @NotNull DialogInventory dialog, @Nullable String element, @NotNull String key, @Nullable String previous,
                          @Nullable String value) {
        if (!(this.plugin.getDialogManager() instanceof ZDialogManager dialogs)) return true;
        Interactions.Change change = new Interactions.Change(dialogs.origin(player, dialog), element, key, previous, value);
        CanvasStateChangeEvent event = new CanvasStateChangeEvent(change);
        event.call();
        if (event.isCancelled()) return false;
        dialogs.getHandlerRegistry().change(change);
        return !change.isRejected();
    }

    @Override
    public void resetClicks(@NotNull Player viewer) {
        this.clicks.reset(viewer.getUniqueId());
    }

    /**
     * Warns once about something a canvas cannot draw. Nothing is reported before the first pack is generated:
     * canvases opened while it is still being generated draw what they can.
     */
    private void reportMissing(@NotNull String what) {
        if (this.pack != null && this.reportedMissing.add(what)) {
            Logger.info("A dialog canvas cannot draw the " + what + ": it is not in the generated resource pack. It is skipped until the pack is generated again.", Logger.LogType.WARNING);
        }
    }

    @Override
    public @NotNull Optional<CanvasElementLoader> getElementLoader(@NotNull String type) {
        return this.registries().registry(Registries.CANVAS_ELEMENT).get(ZMenuKeys.parse(type));
    }

    @Override
    public void regenerate(@NotNull String reason) {
        this.generations.request(reason);
    }

    @Override
    public @NotNull Optional<GeneratedPack> generateForPackBuild(@NotNull String reason) {
        return Optional.ofNullable(this.generate(reason, false));
    }

    private @Nullable ZGeneratedPack generate(@NotNull String reason, boolean allowRebuild) {
        synchronized (this.generationLock) {
            long start = System.nanoTime();
            try {
                this.settings = CanvasSettings.read(this.plugin.getConfig());
                boolean afterStartup = this.serverLoaded;
                this.glyphs.clear();
                Optional<CanvasPackTarget> target = this.getActiveTarget();
                this.vanillaAssets.useOverrides(path -> path.startsWith("assets/zmenu/") ? Optional.empty() : target.flatMap(value -> value.readPackFile(path)));
                this.registries().registry(Registries.GLYPH_PROVIDER).values().forEach(GlyphProvider::reload);
                this.textFonts.load(this.resourcePackFolder);

                AtomicBoolean vanillaGlyph = new AtomicBoolean();
                CanvasRequest request = new CanvasRequest(reference -> {
                    if (reference.startsWith(Key.MINECRAFT_NAMESPACE + ":") || reference.startsWith(MinecraftItemGlyphProvider.PREFIX + ":")) {
                        vanillaGlyph.set(true);
                    }
                    return this.resolveGlyph(reference);
                }, this::providerFor, this.settings.widthMarkerAlpha());
                CanvasChecker checker = new CanvasChecker(request, this.textFonts::get, this::formatForCheck);
                this.canvasBodies().forEach((dialog, bodies) -> bodies.forEach(body -> checker.check(dialog, body)));
                this.reportProblems(this.withoutPendingVanilla(checker.problems()), afterStartup);

                CodepointLock lock = CodepointLock.load(this.resourcePackFolder.resolve("codepoints.lock"));
                List<String> textureVersions = this.textureVersions();
                CanvasPackGenerator.Result result = this.generator.generate(request, lock, this.copiedTextures(textureVersions));
                lock.save();

                SortedMap<String, byte[]> files = new TreeMap<>(result.files());
                RealItemModels.Result realItems = new RealItemModels(this.vanillaAssets).write(request.realItems());
                files.putAll(realItems.files());
                if (this.vanillaAssets.isReady()) this.reportRealItemFailures(realItems.failures());
                Set<RealItemModels.RealItem> written = new HashSet<>(request.realItems());
                written.removeAll(realItems.failures().keySet());
                boolean vanillaFont = request.texts().stream().anyMatch(text -> text.startsWith(VanillaTextFont.NAME + "@"));
                boolean focusOutline = this.settings.focusOutline() != CanvasSettings.FocusOutline.OFF && !files.isEmpty();
                boolean shaderOverlays = this.usesOverlays(target);
                Set<String> otherVersions = new LinkedHashSet<>(vanillaGlyph.get() ? textureVersions : List.of());
                if ((focusOutline || !written.isEmpty()) && shaderOverlays) otherVersions.addAll(this.settings.versions(Bukkit.getMinecraftVersion()).known());
                this.downloadVanillaAssets(vanillaGlyph.get() || vanillaFont || focusOutline || !request.realItems().isEmpty(), otherVersions);
                Map<PackFormat.Overlay, SortedMap<String, byte[]>> overlayFiles = new LinkedHashMap<>();
                if (shaderOverlays) {
                    overlayFiles.putAll(this.focusOutlineOverlays(files));
                    overlayFiles.putAll(this.realItemOverlays(written, files, target));
                } else {
                    this.addFocusOutlineShader(files);
                }
                SortedMap<String, byte[]> allFiles = PackOutput.withOverlays(files, overlayFiles);
                String contentHash = PackOutput.contentHash(allFiles);
                ZGeneratedPack previous = this.pack;
                boolean changed = previous == null || !previous.contentHash().equals(contentHash);

                Path assets = this.resourcePackFolder.resolve("output");
                Path overlaysFolder = this.resourcePackFolder.resolve("overlays");
                Path zip = this.resourcePackFolder.resolve("zmenu-pack.zip");
                Path packFolder = this.resourcePackFolder.resolve("pack");
                List<PackOverlay> overlays = overlayFiles.keySet().stream().map(overlay -> new PackOverlay(overlay.directory(), overlay.range().min().major(),
                        overlay.range().min().minor(), overlay.range().max().major(), overlay.range().max().minor(), overlaysFolder.resolve(overlay.directory()))).toList();
                PackFormat.Range range = this.packRange(files.containsKey(FocusOutlineShader.VERTEX_PATH));
                String mcmeta = PackFormat.mcmeta(range, List.copyOf(overlayFiles.keySet()), "zMenu dialog canvases").toString();

                String sha1;
                if (!changed && previous.mcmeta().equals(mcmeta) && Files.isRegularFile(zip) && Files.isDirectory(assets) && Files.isDirectory(overlaysFolder)
                        && Files.isDirectory(packFolder)) {
                    sha1 = previous.sha1();
                } else {
                    PackOutput.writeFolder(assets, files);
                    PackOutput.writeFolder(overlaysFolder, PackOutput.withOverlays(new TreeMap<>(), overlayFiles));
                    SortedMap<String, byte[]> zipFiles = new TreeMap<>(allFiles);
                    zipFiles.put("pack.mcmeta", mcmeta.getBytes(StandardCharsets.UTF_8));
                    sha1 = PackOutput.writeZip(zip, zipFiles);
                    PackOutput.writeFolder(packFolder, zipFiles);
                }

                ZGeneratedPack generated = new ZGeneratedPack(assets, zip, sha1, contentHash, changed, files.isEmpty() && overlayFiles.isEmpty(), overlays, mcmeta,
                        packFolder);
                this.layout = result.layout();
                this.realItems = Set.copyOf(written);
                checker.lines().forEach((body, lines) -> body.useLines(generated, lines.base(), lines.overlay()));
                this.pack = generated;
                this.reportedMissing.clear();

                if (Configuration.enableInformationMessage && changed) {
                    Logger.info("Generated the dialog canvas resource pack (" + files.size() + " files, " + request.glyphs().size() + " image positions and "
                            + request.texts().size() + " text fonts) in " + (System.nanoTime() - start) / 1_000_000 + " ms because " + reason);
                    if (!checker.variantCounts().isEmpty()) {
                        Logger.info("Pack variants by dialog: " + String.join(", ", checker.variantCounts().entrySet().stream()
                                .map(entry -> entry.getKey() + " " + entry.getValue()).toList()));
                    }
                }
                this.deliver(generated, allowRebuild);
                return generated;
            } catch (IOException | RuntimeException exception) {
                Logger.info("Could not generate the dialog canvas resource pack: " + exception.getMessage(), Logger.LogType.ERROR);
                if (Configuration.enableDebug) Logger.error(exception);
                return null;
            }
        }
    }

    /**
     * @return The client versions whose textures are checked before pointing at them: the versions of the
     * pack with {@code vanilla-textures: reference}, none otherwise.
     */
    private @NotNull List<String> textureVersions() {
        if (this.settings.vanillaTextures() != CanvasSettings.VanillaTextures.REFERENCE) return List.of();
        return this.settings.versions(Bukkit.getMinecraftVersion()).known();
    }

    /**
     * @param versions The client versions to check, from {@link #textureVersions()}.
     * @return Which textures the pack copies: every texture of the client, except with
     * {@code vanilla-textures: reference} the ones every version has. A version not downloaded yet counts
     * as missing the texture.
     */
    private @NotNull Predicate<Key> copiedTextures(@NotNull List<String> versions) {
        if (this.settings.vanillaTextures() != CanvasSettings.VanillaTextures.REFERENCE) {
            return texture -> texture.namespace().equals(Key.MINECRAFT_NAMESPACE);
        }
        Map<String, VanillaAssets> assets = this.vanillaAssetsSet.get(versions);
        return texture -> {
            if (!texture.namespace().equals(Key.MINECRAFT_NAMESPACE)) return false;
            List<String> missing = assets.entrySet().stream()
                    .filter(entry -> entry.getValue().isReady() && !entry.getValue().hasTexture(texture))
                    .map(Map.Entry::getKey).toList();
            if (!missing.isEmpty() && this.reportedMissing.add("texture:" + texture.asString())) {
                Logger.info("The texture " + texture.asString() + " does not exist in the Minecraft " + String.join(", ", missing)
                        + " client, so it is copied into the dialog canvas pack", Logger.LogType.WARNING);
            }
            return !missing.isEmpty() || assets.values().stream().anyMatch(value -> !value.isReady());
        };
    }

    /**
     * @param serverShader True when the base of the pack holds the shader of the server's version, which
     *                     only that version can compile: the pack then declares that version only.
     */
    private @NotNull PackFormat.Range packRange(boolean serverShader) {
        if (serverShader) {
            PackFormat.Format format = this.vanillaAssets.packFormat().orElseGet(() -> PackFormat.forVersion(this.vanillaAssets.getVersion()));
            return new PackFormat.Range(format, format);
        }
        PackVersions versions = this.settings.versions(Bukkit.getMinecraftVersion());
        VanillaAssets oldest = this.vanillaAssetsSet.get(versions.min());
        return versions.range(oldest.packFormat().orElse(null));
    }

    /**
     * @param target The active target.
     * @return True if the pack players get holds the overlays ({@link CanvasPackTarget#supportsOverlays()}),
     * or there is no target and the zip is the pack. Otherwise the pack gets the shader of the server's
     * version in the base instead.
     */
    private boolean usesOverlays(@NotNull Optional<CanvasPackTarget> target) {
        return target.map(CanvasPackTarget::supportsOverlays).orElse(true);
    }

    private @NotNull List<int[]> canvasSizes() {
        List<int[]> canvases = new ArrayList<>();
        this.canvasBodies().values().forEach(bodies -> bodies.forEach(body ->
                canvases.add(new int[]{body.getCanvasWidth().fixedOrFallback(), body.getCanvasHeight().fixedOrFallback()})));
        return canvases;
    }

    private @NotNull Optional<Map<String, String>> patchedShaders(@NotNull VanillaAssets assets, @NotNull List<int[]> canvases) {
        Optional<String> vertex = assets.text(FocusOutlineShader.VERTEX_PATH);
        Optional<String> fragment = assets.text(FocusOutlineShader.FRAGMENT_PATH);
        if (vertex.isEmpty() || fragment.isEmpty()) return Optional.empty();
        return FocusOutlineShader.patch(vertex.get(), fragment.get(), canvases, this.settings.focusOutline() == CanvasSettings.FocusOutline.DEBUG);
    }

    /**
     * Patches the gui shaders of every client version of the pack, each into an overlay for its formats.
     * Consecutive versions with the same patched shaders share an overlay. A version not downloaded yet, or
     * whose shaders the patch does not know, gets no overlay and keeps its outline.
     *
     * @param files The base files.
     * @return The overlays, oldest first.
     */
    private @NotNull Map<PackFormat.Overlay, SortedMap<String, byte[]>> focusOutlineOverlays(@NotNull SortedMap<String, byte[]> files) {
        Map<PackFormat.Overlay, SortedMap<String, byte[]>> overlays = new LinkedHashMap<>();
        if (this.settings.focusOutline() == CanvasSettings.FocusOutline.OFF || files.isEmpty()) return overlays;
        List<int[]> canvases = this.canvasSizes();
        List<String> skipped = new ArrayList<>();

        Map<String, String> bandShaders = null;
        PackFormat.Format bandMin = null;
        PackFormat.Format bandMax = null;
        for (String version : this.settings.versions(Bukkit.getMinecraftVersion()).known()) {
            VanillaAssets assets = this.vanillaAssetsSet.get(version);
            Optional<Map<String, String>> shaders = assets.isReady() ? this.patchedShaders(assets, canvases) : Optional.empty();
            PackFormat.Format format = assets.packFormat().orElseGet(() -> PackFormat.forVersion(version));
            if (shaders.isPresent() && shaders.get().equals(bandShaders)) {
                bandMax = format;
                continue;
            }
            if (bandShaders != null) addShaderOverlay(overlays, bandShaders, bandMin, bandMax);
            bandShaders = shaders.orElse(null);
            bandMin = format;
            bandMax = format;
            if (shaders.isEmpty()) skipped.add(version);
        }
        if (bandShaders != null) addShaderOverlay(overlays, bandShaders, bandMin, bandMax);

        if (!skipped.isEmpty()) {
            this.reportTargetProblem("dialog-canvas.hide-focus-outline is on, but the gui shader of the Minecraft " + String.join(", ", skipped)
                    + " client is not downloaded yet or has changed: the click outline stays for these versions");
        }
        return overlays;
    }

    /**
     * Writes the real items again for each other client version of the pack, from its client files and the files the
     * target's pack gives that version ({@link CanvasPackTarget#readPackFile(String, int, int)}), and keeps the item
     * definitions that differ from the base in overlays. Consecutive versions with the same definitions share an
     * overlay. A real item a version cannot draw draws nothing there; a version not downloaded yet gets the base.
     * Versions before 26.1 are skipped: they never get real items ({@link #drawsRealItems(Player)}).
     *
     * @param written The real items of the base.
     * @param base    The base files.
     * @param target  The active target.
     * @return The overlays, oldest first.
     */
    private @NotNull Map<PackFormat.Overlay, SortedMap<String, byte[]>> realItemOverlays(@NotNull Set<RealItemModels.RealItem> written,
                                                                                         @NotNull SortedMap<String, byte[]> base,
                                                                                         @NotNull Optional<CanvasPackTarget> target) {
        Map<PackFormat.Overlay, SortedMap<String, byte[]>> overlays = new LinkedHashMap<>();
        if (written.isEmpty()) return overlays;
        SortedMap<String, byte[]> band = null;
        PackFormat.Format bandMin = null;
        PackFormat.Format bandMax = null;
        for (String version : this.settings.versions(Bukkit.getMinecraftVersion()).known()) {
            VanillaAssets client = this.vanillaAssetsSet.get(version);
            PackFormat.Format format = client.packFormat().orElseGet(() -> PackFormat.forVersion(version));
            boolean skipped = version.equals(this.vanillaAssets.getVersion()) || !client.isReady() || MinecraftVersion.parse(version).isBefore(ITEM_TRANSFORMATIONS);
            SortedMap<String, byte[]> files = skipped
                    ? new TreeMap<>() : realItemDifferences(written, base, client, format, target);
            if (band != null && sameFiles(band, files)) {
                bandMax = format;
                continue;
            }
            if (band != null && !band.isEmpty()) overlays.put(bandOverlay("zmenu_real_", bandMin, bandMax), band);
            band = files;
            bandMin = format;
            bandMax = format;
        }
        if (band != null && !band.isEmpty()) overlays.put(bandOverlay("zmenu_real_", bandMin, bandMax), band);
        return overlays;
    }

    private static @NotNull SortedMap<String, byte[]> realItemDifferences(@NotNull Set<RealItemModels.RealItem> written, @NotNull SortedMap<String, byte[]> base,
                                                                          @NotNull VanillaAssets client, @NotNull PackFormat.Format format,
                                                                          @NotNull Optional<CanvasPackTarget> target) {
        PackVersionAssets assets = new PackVersionAssets(client, path -> path.startsWith("assets/zmenu/") ? Optional.empty()
                : target.flatMap(value -> value.readPackFile(path, format.major(), format.minor())));
        RealItemModels.Result result = new RealItemModels(assets).write(written);
        SortedMap<String, byte[]> differences = new TreeMap<>();
        for (RealItemModels.RealItem item : written) {
            String path = RealItemModels.definitionPath(item);
            byte[] own = result.failures().containsKey(item) ? RealItemModels.emptyDefinition() : result.files().get(path);
            if (own != null && !Arrays.equals(own, base.get(path))) differences.put(path, own);
        }
        result.files().forEach((path, own) -> {
            if (RealItemModels.isFrontLitModel(path) && !Arrays.equals(own, base.get(path))) differences.put(path, own);
        });
        return differences;
    }

    private static boolean sameFiles(@NotNull SortedMap<String, byte[]> first, @NotNull SortedMap<String, byte[]> second) {
        if (!first.keySet().equals(second.keySet())) return false;
        return first.entrySet().stream().allMatch(entry -> Arrays.equals(entry.getValue(), second.get(entry.getKey())));
    }

    private static @NotNull PackFormat.Overlay bandOverlay(@NotNull String prefix, @NotNull PackFormat.Format min, @NotNull PackFormat.Format max) {
        String directory = prefix + min.major() + (max.major() == min.major() ? "" : "_" + max.major());
        return new PackFormat.Overlay(directory, new PackFormat.Range(min, max));
    }

    private static void addShaderOverlay(@NotNull Map<PackFormat.Overlay, SortedMap<String, byte[]>> overlays, @NotNull Map<String, String> shaders,
                                         @NotNull PackFormat.Format min, @NotNull PackFormat.Format max) {
        SortedMap<String, byte[]> files = new TreeMap<>();
        shaders.forEach((path, source) -> files.put(path, source.getBytes(StandardCharsets.UTF_8)));
        overlays.put(bandOverlay("zmenu_gui_", min, max), files);
    }

    private void addFocusOutlineShader(@NotNull SortedMap<String, byte[]> files) {
        if (this.settings.focusOutline() == CanvasSettings.FocusOutline.OFF || files.isEmpty()) return;
        Optional<Map<String, String>> shaders = this.patchedShaders(this.vanillaAssets, this.canvasSizes());
        if (shaders.isPresent()) {
            shaders.get().forEach((path, source) -> files.put(path, source.getBytes(StandardCharsets.UTF_8)));
        } else {
            this.reportTargetProblem("dialog-canvas.hide-focus-outline is on, but the gui shader of the Minecraft " + this.vanillaAssets.getVersion()
                    + " client is not downloaded yet or has changed: the click outline stays");
        }
    }

    /**
     * Gives the pack to the active target. When the target's plugin has not built its pack with these files yet,
     * it is asked to rebuild, or the console is told how, once for each set of files: generating the same files
     * again does not ask again.
     */
    private void deliver(@NotNull ZGeneratedPack generated, boolean mayRebuild) {
        Optional<CanvasPackTarget> optional = this.getActiveTarget();
        this.sentByZMenu = optional.map(target -> target.key().equals(ZMenuKeys.key(StandaloneCanvasPackTarget.NAME))).orElse(false);
        if (optional.isEmpty()) return;
        CanvasPackTarget target = optional.get();
        boolean outdated = target.install(generated);
        if (!outdated) {
            this.rebuildAsked = null;
            return;
        }
        if (!mayRebuild) return;
        String asked = target.key().asString() + "@" + generated.contentHash();
        if (asked.equals(this.rebuildAsked)) return;
        this.rebuildAsked = asked;
        if (this.settings.autoRebuild()) {
            target.requestRebuild();
        } else {
            Logger.info("The dialog canvas files changed: " + target.rebuildHint() + " so players get them");
        }
    }

    private @NotNull Map<String, List<DialogCanvasBody>> canvasBodies() {
        Map<String, List<DialogCanvasBody>> bodies = new LinkedHashMap<>();
        DialogService dialogManager = this.plugin.getDialogManager();
        if (dialogManager == null) return bodies;
        for (DialogInventory dialog : dialogManager.getDialogs()) {
            List<DialogCanvasBody> canvases = new ArrayList<>();
            for (BodyButton body : dialog.getBodyButtons()) collect(body, canvases);
            if (!canvases.isEmpty()) bodies.computeIfAbsent(dialog.getFileName(), key -> new ArrayList<>()).addAll(canvases);
        }
        return bodies;
    }

    private @NotNull Component formatForCheck(@NotNull String text) {
        return this.plugin.getMetaUpdater().getComponent(text);
    }

    /**
     * Leaves out the {@code minecraft:} glyphs reported missing while the server version's client is not
     * downloaded yet but will be: the pack is generated again once it is, and they are checked then.
     *
     * @param found The problems by dialog.
     * @return The problems to report now.
     */
    private @NotNull Map<String, List<String>> withoutPendingVanilla(@NotNull Map<String, List<String>> found) {
        if (this.vanillaAssets.isReady() || !this.settings.downloadVanillaAssets()) return found;
        String pending = "the glyph " + Key.MINECRAFT_NAMESPACE + ":";
        String pendingItem = "the glyph " + MinecraftItemGlyphProvider.PREFIX + ":";
        Map<String, List<String>> kept = new LinkedHashMap<>();
        found.forEach((dialog, list) -> {
            List<String> rest = list.stream().filter(problem -> !problem.contains(pending) && !problem.contains(pendingItem)).toList();
            if (!rest.isEmpty()) kept.put(dialog, rest);
        });
        return kept;
    }

    /**
     * Warns about the real items drawn as icons, each once: generating the pack again with the same failures
     * reports nothing, like {@link #reportProblems(Map, boolean)}.
     */
    private void reportRealItemFailures(@NotNull Map<RealItemModels.RealItem, String> failures) {
        Set<String> messages = new LinkedHashSet<>();
        failures.forEach((item, failure) -> messages.add("Cannot draw the real item " + item.item().asString() + ", it is drawn as an icon: " + failure));
        Set<String> previous = this.reportedRealItemFailures;
        this.reportedRealItemFailures = Set.copyOf(messages);
        for (String message : messages) {
            if (!previous.contains(message)) Logger.info(message, Logger.LogType.WARNING);
        }
    }

    /**
     * Logs the problems found, once. Those found while the server starts are not logged: the plugins enabled after
     * zMenu may still add the tags and glyphs they miss, so the canvases are checked again once it has started.
     *
     * @param found        The problems by dialog.
     * @param afterStartup True if the server had started before the canvases were checked.
     */
    private void reportProblems(@NotNull Map<String, List<String>> found, boolean afterStartup) {
        this.problems = found;
        if (!afterStartup) {
            if (this.serverLoaded) this.checkAgainAfterStartup(); // it started during this check
            return;
        }
        if (found.equals(this.loggedProblems)) return;
        this.loggedProblems = found;
        found.forEach((dialog, list) -> {
            Logger.info("The canvases of the dialog " + dialog + " have " + list.size() + (list.size() == 1 ? " problem:" : " problems:"), Logger.LogType.WARNING);
            for (String problem : list) Logger.info("  - " + problem, Logger.LogType.WARNING);
        });
    }

    private void checkAgainAfterStartup() {
        if (!this.problems.isEmpty()) this.regenerate("the server has started");
    }

    private static void collect(@Nullable Button button, @NotNull List<DialogCanvasBody> bodies) {
        while (button != null) {
            if (button instanceof DialogCanvasBody canvasBody) bodies.add(canvasBody);
            button = button.getElseButton();
        }
    }

    @Override
    public @NotNull Optional<GeneratedPack> getGeneratedPack() {
        return Optional.ofNullable(this.pack);
    }

    @Override
    public @NotNull Optional<CanvasPackTarget> getActiveTarget() {
        List<CanvasPackTarget> targets = this.registries().registry(Registries.CANVAS_PACK_TARGET).values();
        String name = this.settings.target();

        if (CanvasSettings.AUTO.equalsIgnoreCase(name)) {
            Key none = ZMenuKeys.key(NoneCanvasPackTarget.NAME);
            Key standalone = ZMenuKeys.key(StandaloneCanvasPackTarget.NAME);
            List<CanvasPackTarget> hosts = targets.stream()
                    .filter(target -> !target.key().equals(none) && !target.key().equals(standalone))
                    .filter(CanvasPackTarget::isAvailable)
                    .toList();
            if (hosts.size() == 1) return Optional.of(hosts.getFirst());
            if (hosts.size() > 1) {
                this.reportTargetProblem("Several resource pack plugins are installed (" + String.join(", ", hosts.stream().map(target -> target.key().value()).toList())
                        + "): choose the one zMenu adds its dialog canvas files to with dialog-canvas.resource-pack.target in config.yml");
                return targets.stream().filter(target -> target.key().equals(none)).findFirst();
            }
            Optional<CanvasPackTarget> standaloneTarget = targets.stream().filter(target -> target.key().equals(standalone)).filter(CanvasPackTarget::isAvailable).findFirst();
            return standaloneTarget.isPresent() ? standaloneTarget : targets.stream().filter(target -> target.key().equals(none)).findFirst();
        }

        Optional<CanvasPackTarget> target = this.registries().registry(Registries.CANVAS_PACK_TARGET).get(ZMenuKeys.parse(name));
        if (target.isEmpty() || !target.get().isAvailable()) {
            this.reportTargetProblem("The dialog canvas pack target " + name + " is unknown or its plugin is not installed, zMenu's files are left in " + this.resourcePackFolder);
            return Optional.empty();
        }
        return target;
    }

    private void reportTargetProblem(@NotNull String message) {
        if (message.equals(this.reportedTargetProblem)) return;
        this.reportedTargetProblem = message;
        Logger.info(message, Logger.LogType.WARNING);
    }

    @Override
    public @NotNull Optional<Key> realItemModel(@NotNull Key item, int dx, int dy) {
        return this.realItemModel(item, dx, dy, RealItemPose.DEFAULT);
    }

    @Override
    public @NotNull Optional<Key> realItemModel(@NotNull Key item, int dx, int dy, @NotNull RealItemPose pose) {
        return this.realItems.contains(new RealItemModels.RealItem(item, dx, dy, pose)) ? Optional.of(RealItemModels.itemModel(item, dx, dy, pose))
                : Optional.empty();
    }

    @Override
    public @NotNull Player viewer(@NotNull Player builtFor) {
        if (!(this.plugin.getDialogManager() instanceof ZDialogManager dialogs)) return builtFor;
        UUID viewer = dialogs.getClicks().viewer();
        if (viewer == null || viewer.equals(builtFor.getUniqueId())) return builtFor;
        Player player = Bukkit.getPlayer(viewer);
        return player == null ? builtFor : player;
    }

    @Override
    public boolean canSeeCanvas(@NotNull Player player) {
        if (this.isBedrockPlayer(player)) return false;
        return this.settings.requirePack().showsCanvas(this.getResourcePackStatus(player.getUniqueId()).orElse(null), this.sentByZMenu);
    }

    @Override
    public boolean isBedrockPlayer(@NotNull Player player) {
        BedrockService bedrockManager = this.plugin.getBedrockManager();
        if (bedrockManager == null) return false;
        try {
            return bedrockManager.isBedrockPlayer(player);
        } catch (LinkageError error) {
            return false;
        }
    }

    @Override
    public void reportResourcePack(@NotNull UUID player, @Nullable UUID pack, boolean loaded) {
        UUID packId = pack == null ? UNKNOWN_PACK : pack;
        this.packStatus.compute(player, (uuid, current) -> {
            Map<UUID, Boolean> packs = new HashMap<>(current == null ? Map.of() : current.packs());
            packs.put(packId, loaded);
            return new PackStatus(Map.copyOf(packs), System.currentTimeMillis());
        });
    }

    @Override
    public @NotNull Optional<Boolean> getResourcePackStatus(@NotNull UUID player) {
        PackStatus status = this.packStatus.get(player);
        if (status == null) return Optional.empty();
        if (this.sentByZMenu) return Optional.ofNullable(status.packs().get(StandaloneCanvasPackTarget.PACK_ID));
        return Optional.of(!status.packs().containsValue(false));
    }

    /**
     * What a player's client last answered to each resource pack.
     *
     * @param packs      By pack id, true if the pack loaded, false if it was declined or failed.
     * @param reportedAt When the last answer was reported, to forget players who left during the configuration phase.
     */
    private record PackStatus(@NotNull Map<UUID, Boolean> packs, long reportedAt) {
    }

    @Override
    public @NotNull Map<String, List<String>> getProblems() {
        return this.problems;
    }

    @Override
    public @NotNull CanvasStateService getStateService() {
        return this.stateService;
    }

    @Override
    public void reopen(@NotNull Player player, @NotNull String dialog) {
        DialogService dialogManager = this.plugin.getDialogManager();
        if (dialogManager == null) return;
        dialogManager.getDialog(dialog).ifPresent(inventory -> this.plugin.getScheduler().runAtEntity(player, task -> {
            this.stateService.markReopen(player.getUniqueId(), ZDialogManager.reference(inventory));
            try {
                MenuSession session = this.plugin.getInventoryManager().session(player);
                MenuOpenRequest request = MenuOpenRequest.builder(player, inventory).cause(OpenCause.REFRESH).build();
                if (session.currentMenu().orElse(null) == inventory) {
                    request = request.withHistory(session.history()).withData(session.data());
                }
                dialogManager.open(request);
            } finally {
                this.stateService.cancelReopen(player.getUniqueId(), ZDialogManager.reference(inventory));
            }
        }));
    }

    @Override
    public @NotNull CanvasCondition condition(@NotNull String raw) {
        return VisibleCondition.parse(raw);
    }

    @Override
    public @NotNull Path getResourcePackFolder() {
        return this.resourcePackFolder;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        this.serverLoaded = true;
        this.checkAgainAfterStartup();
    }

    @EventHandler
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        if (Configuration.enableDebug) {
            Logger.info("[Canvas] Resource pack " + event.getID() + " of " + event.getPlayer().getName() + " in the world: " + event.getStatus());
        }
        switch (event.getStatus()) {
            case SUCCESSFULLY_LOADED -> this.reportResourcePack(event.getPlayer().getUniqueId(), event.getID(), true);
            case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> this.reportResourcePack(event.getPlayer().getUniqueId(), event.getID(), false);
            default -> {
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.packStatus.remove(event.getPlayer().getUniqueId());
        this.stateService.clear(event.getPlayer().getUniqueId());
        long now = System.currentTimeMillis();
        this.packStatus.entrySet().removeIf(entry -> now - entry.getValue().reportedAt() > STALE_PACK_STATUS_MILLIS && Bukkit.getPlayer(entry.getKey()) == null);
    }
}
