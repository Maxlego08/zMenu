package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.animation.slot.SlotAnimationLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.annotation.AutoButtonLoader;
import fr.maxlego08.menu.api.annotation.AutoCanvasPackTarget;
import fr.maxlego08.menu.api.annotation.AutoCommandArgumentType;
import fr.maxlego08.menu.api.annotation.AutoCommandArgumentValidator;
import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.AutoFontImage;
import fr.maxlego08.menu.api.annotation.AutoGlyphProvider;
import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.annotation.AutoItemStackSimilar;
import fr.maxlego08.menu.api.annotation.AutoListener;
import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.AutoPermissibleLoader;
import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.annotation.AutoSlotAnimationLoader;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.command.CommandArgumentValidator;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.dialog.canvas.CanvasPackTarget;
import fr.maxlego08.menu.api.dialog.canvas.GlyphProvider;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.loader.ClassRegistry;
import fr.maxlego08.menu.api.registry.AutoRegistration;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryManager;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.api.rule.RuleLoader;
import fr.maxlego08.menu.common.utils.version.VersionFilter;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Knows, for each {@code @Auto*} annotation, the type its classes must have, the constructors they may be built with
 * and where they are registered. Used by zMenu's own startup ({@link #registerZMenu(Kind)}), and for the addons by
 * {@link MenuPlugin#registerAutoClasses(Plugin)} ({@link #registerAddon(Plugin)}).
 */
public final class AutoRegistrar {

    public static final Kind<PermissibleLoader> PERMISSIBLE = new Kind<>(AutoPermissibleLoader.class, PermissibleLoader.class,
            List.of(menuPlugin(false), (clazz, registrar, owner) -> clazz.getConstructor(ButtonService.class).newInstance(registrar.plugin.getButtonManager()), noArgs()),
            (registrar, owner, loader) -> registrar.registries.writable(Registries.PERMISSIBLE).register(owner, loader));

    public static final Kind<ActionLoader> ACTION = new Kind<>(AutoActionLoader.class, ActionLoader.class,
            List.of(menuPlugin(false), noArgs()),
            (registrar, owner, loader) -> registrar.registries.writable(Registries.ACTION).register(owner, loader, loader.aliases()));

    /**
     * zMenu's own button loaders are owned by {@link ButtonLoader#getPlugin()}, an addon's by the addon.
     */
    public static final Kind<ButtonLoader> BUTTON = new Kind<>(AutoButtonLoader.class, ButtonLoader.class,
            List.of(menuPlugin(false), plugin(), noArgs()),
            (registrar, owner, loader) -> registrar.registries.writable(Registries.BUTTON).register(owner == registrar.plugin ? loader.getPlugin() : owner, loader, loader.aliases()));

    public static final Kind<ItemStackSimilar> ITEM_STACK_SIMILAR = new Kind<>(AutoItemStackSimilar.class, ItemStackSimilar.class,
            List.of(noArgs()),
            (registrar, owner, similar) -> registrar.registries.writable(Registries.ITEM_VERIFICATION).register(owner, similar));

    public static final Kind<CommandArgumentValidator> COMMAND_ARGUMENT_VALIDATOR = new Kind<>(AutoCommandArgumentValidator.class, CommandArgumentValidator.class,
            List.of(noArgs(), menuPlugin(false), plugin()),
            (registrar, owner, validator) -> registrar.registries.writable(Registries.COMMAND_ARGUMENT_VALIDATOR).register(owner, validator));

    public static final Kind<CommandArgumentType> COMMAND_ARGUMENT_TYPE = new Kind<>(AutoCommandArgumentType.class, CommandArgumentType.class,
            List.of(noArgs(), menuPlugin(false), plugin()),
            (registrar, owner, type) -> registrar.registries.writable(Registries.COMMAND_ARGUMENT_TYPE).register(owner, type));

    public static final Kind<SlotAnimationLoader> SLOT_ANIMATION = new Kind<>(AutoSlotAnimationLoader.class, SlotAnimationLoader.class,
            List.of(noArgs(), menuPlugin(false)),
            (registrar, owner, loader) -> {
                WritableRegistry<SlotAnimationLoader> registry = registrar.registries.writable(Registries.SLOT_ANIMATION);
                registry.register(owner, loader);
                for (Key alias : loader.aliases()) {
                    registry.alias(owner.getName(), alias, loader.key());
                }
            });

    public static final Kind<ItemComponentLoader> COMPONENT = new Kind<>(AutoComponentLoader.class, ItemComponentLoader.class,
            List.of(noArgs(), menuPlugin(true)),
            (registrar, owner, loader) -> registrar.registries.writable(Registries.ITEM_COMPONENT).register(owner, loader, loader.aliases()));

    public static final Kind<RuleLoader> RULE = new Kind<>(AutoRuleLoader.class, RuleLoader.class,
            List.of(noArgs(), menuPlugin(true)),
            (registrar, owner, loader) -> registrar.registries.writable(Registries.RULE).register(owner, loader, loader.aliases()));

    /**
     * Registered as Bukkit listeners of their owner.
     */
    public static final Kind<Listener> LISTENER = new Kind<>(AutoListener.class, Listener.class,
            List.of(menuPlugin(true), noArgs()),
            (registrar, owner, listener) -> Bukkit.getPluginManager().registerEvents(listener, owner));

    public static final Kind<MaterialLoader> MATERIAL_LOADER = new Kind<>(AutoMaterialLoader.class, MaterialLoader.class,
            List.of(menuPlugin(true), noArgs()),
            (registrar, owner, loader) -> registrar.registries.writable(Registries.MATERIAL_LOADER).register(owner, loader));

    /**
     * A provider that is also a {@link Listener} is registered as a Bukkit listener of its owner.
     */
    public static final Kind<GlyphProvider> GLYPH_PROVIDER = new Kind<>(AutoGlyphProvider.class, GlyphProvider.class,
            List.of(menuPlugin(true), noArgs()),
            (registrar, owner, provider) -> {
                registrar.registries.writable(Registries.GLYPH_PROVIDER).register(owner, provider);
                if (provider instanceof Listener listener) Bukkit.getPluginManager().registerEvents(listener, owner);
            });

    /**
     * A target that is also a {@link Listener} is registered as a Bukkit listener of its owner.
     */
    public static final Kind<CanvasPackTarget> CANVAS_PACK_TARGET = new Kind<>(AutoCanvasPackTarget.class, CanvasPackTarget.class,
            List.of(menuPlugin(true), noArgs()),
            (registrar, owner, target) -> {
                registrar.registries.writable(Registries.CANVAS_PACK_TARGET).register(owner, target);
                if (target instanceof Listener listener) Bukkit.getPluginManager().registerEvents(listener, owner);
            });

    /**
     * Every annotation an addon may use, by annotation name.
     */
    private static final Map<String, Kind<?>> KINDS = new LinkedHashMap<>();

    /**
     * The annotations only zMenu's startup handles: an addon's classes using them are reported, not registered.
     */
    private static final Set<String> STARTUP_ONLY = Set.of(AutoHook.class.getName(), AutoFontImage.class.getName());

    static {
        for (Kind<?> kind : List.of(PERMISSIBLE, ACTION, BUTTON, ITEM_STACK_SIMILAR, COMMAND_ARGUMENT_VALIDATOR, COMMAND_ARGUMENT_TYPE,
                SLOT_ANIMATION, COMPONENT, RULE, LISTENER, MATERIAL_LOADER, GLYPH_PROVIDER, CANVAS_PACK_TARGET)) {
            KINDS.put(kind.annotation().getName(), kind);
        }
    }

    private final MenuPlugin plugin;
    private final RegistryManager registries;

    /**
     * @param plugin     zMenu
     * @param registries zMenu's registries
     */
    public AutoRegistrar(@NotNull MenuPlugin plugin, @NotNull RegistryManager registries) {
        this.plugin = plugin;
        this.registries = registries;
    }

    private static Strategy noArgs() {
        return (clazz, registrar, owner) -> clazz.getDeclaredConstructor().newInstance();
    }

    private static Strategy menuPlugin(boolean declared) {
        return (clazz, registrar, owner) -> (declared ? clazz.getDeclaredConstructor(MenuPlugin.class) : clazz.getConstructor(MenuPlugin.class)).newInstance(registrar.plugin);
    }

    private static Strategy plugin() {
        return (clazz, registrar, owner) -> clazz.getConstructor(Plugin.class).newInstance(owner);
    }

    /**
     * Registers zMenu's own classes annotated with the annotation of {@code kind}, as each scan site did; a name
     * clash is thrown to the {@link ClassRegistry}, which logs it.
     *
     * @return the number of classes registered
     */
    public <T> int registerZMenu(@NotNull Kind<T> kind) {
        return this.registerZMenu(kind, null);
    }

    /**
     * Registers zMenu's own classes annotated with the annotation of {@code kind}.
     *
     * @param onClash given the name clashes instead of throwing them, if not null
     * @return the number of classes registered
     */
    public <T> int registerZMenu(@NotNull Kind<T> kind, @Nullable Consumer<RegistrationException> onClash) {
        ClassRegistry<T, MenuPlugin> registry = ClassRegistry.of(kind.type(), value -> {
            try {
                kind.target().register(this, this.plugin, value);
            } catch (RegistrationException exception) {
                if (onClash == null) throw exception;
                onClash.accept(exception);
            }
        });
        for (Strategy strategy : kind.strategies()) {
            registry.tryConstructor((clazz, owner) -> strategy.create(clazz, this, owner));
        }
        registry.errorLogger(Logger::error);
        return VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, kind.annotation(), registry);
    }

    /**
     * Registers the {@code @Auto*} classes of an addon's own index, owned by the addon.
     *
     * @see MenuPlugin#registerAutoClasses(Plugin)
     */
    public @NotNull AutoRegistration registerAddon(@NotNull Plugin addon) {
        if (addon == this.plugin) throw new IllegalArgumentException("zMenu registers its own classes at startup");
        ClassLoader classLoader = addon.getClass().getClassLoader();
        Map<String, Set<String>> index = VersionFilter.ownIndex(classLoader, addon.getClass(), this.plugin.getClass().getClassLoader());
        return this.registerAddon(addon, classLoader, index, VersionFilter::passes);
    }

    /**
     * Registers the classes of {@code index}, loaded with {@code classLoader}, owned by {@code addon}.
     */
    @NotNull AutoRegistration registerAddon(@NotNull Plugin addon, @NotNull ClassLoader classLoader, @NotNull Map<String, Set<String>> index,
                                            @NotNull Predicate<Class<?>> filter) {
        Map<String, Integer> registered = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();

        for (Map.Entry<String, Set<String>> entry : new TreeMap<>(index).entrySet()) {
            String annotationName = entry.getKey();
            String simpleName = annotationName.substring(annotationName.lastIndexOf('.') + 1);
            Kind<?> kind = KINDS.get(annotationName);
            for (String className : entry.getValue()) {
                if (kind == null) {
                    failures.add(className + ": @" + simpleName + (STARTUP_ONLY.contains(annotationName) ? " is not supported for addons, zMenu's startup is over" : " is not a zMenu annotation"));
                    continue;
                }
                String failure = this.registerAddonClass(addon, classLoader, kind, className, filter);
                if (failure == null) {
                    registered.merge(simpleName, 1, Integer::sum);
                } else if (!failure.isEmpty()) {
                    failures.add(className + ": " + failure);
                }
            }
        }

        AutoRegistration result = new AutoRegistration(registered, failures);
        for (String failure : result.failures()) {
            Logger.error("Could not register an auto class of " + addon.getName() + ", " + failure);
        }
        return result;
    }

    /**
     * @return null when registered, an empty string when the class is skipped by its filters, else why it failed
     */
    private <T> @Nullable String registerAddonClass(Plugin addon, ClassLoader classLoader, Kind<T> kind, String className, Predicate<Class<?>> filter) {
        Class<?> clazz;
        try {
            clazz = Class.forName(className, false, classLoader);
            if (!kind.type().isAssignableFrom(clazz)) return "it is not a " + kind.type().getSimpleName();
            if (!filter.test(clazz)) return "";
        } catch (Throwable throwable) {
            return "could not load it: " + throwable;
        }

        List<Strategy> strategies = new ArrayList<>(kind.strategies());
        strategies.add((type, registrar, owner) -> type.getConstructor(owner.getClass()).newInstance(owner));
        strategies.add(plugin());
        strategies.add(menuPlugin(false));
        strategies.add(noArgs());

        Throwable failure = null;
        for (Strategy strategy : strategies) {
            T value;
            try {
                Object instance = strategy.create(clazz, this, addon);
                if (!kind.type().isInstance(instance)) continue;
                value = kind.type().cast(instance);
            } catch (NoSuchMethodException ignored) {
                continue;
            } catch (InvocationTargetException exception) {
                if (failure == null) failure = exception.getCause() == null ? exception : exception.getCause();
                continue;
            } catch (Throwable throwable) {
                if (failure == null) failure = throwable;
                continue;
            }
            try {
                kind.target().register(this, addon, value);
                return null;
            } catch (Throwable throwable) {
                return "could not register it: " + throwable.getMessage();
            }
        }
        return failure == null ? "no constructor taking the MenuPlugin, " + addon.getClass().getSimpleName() + ", a Plugin or nothing" : "its constructor threw " + failure;
    }

    /**
     * Builds a class of the index.
     */
    @FunctionalInterface
    public interface Strategy {
        Object create(@NotNull Class<?> clazz, @NotNull AutoRegistrar registrar, @NotNull Plugin owner) throws Exception;
    }

    /**
     * Registers a built value, owned by {@code owner}.
     */
    @FunctionalInterface
    public interface Target<T> {
        void register(@NotNull AutoRegistrar registrar, @NotNull Plugin owner, @NotNull T value);
    }

    /**
     * An {@code @Auto*} annotation: the type of its classes, the constructors tried in order, and where they go.
     */
    public record Kind<T>(@NotNull Class<? extends Annotation> annotation, @NotNull Class<T> type, @NotNull List<Strategy> strategies,
                          @NotNull Target<T> target) {
    }
}
