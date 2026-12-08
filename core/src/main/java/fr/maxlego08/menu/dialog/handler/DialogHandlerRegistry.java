package fr.maxlego08.menu.dialog.handler;

import fr.maxlego08.menu.api.dialog.handler.CanvasChange;
import fr.maxlego08.menu.api.dialog.handler.CanvasClick;
import fr.maxlego08.menu.api.dialog.handler.DialogHandlers;
import fr.maxlego08.menu.api.dialog.handler.DialogInteraction;
import fr.maxlego08.menu.api.dialog.handler.DialogResponse;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The dialog handlers of every plugin, bound by dialog name ({@code <plugin>:<name>}) and element, key or button
 * name, read in any case.
 */
public final class DialogHandlerRegistry {

    private record Entry<T>(@NotNull Plugin plugin, @NotNull String dialog, @NotNull String name, @NotNull Consumer<T> handler) {

        boolean matches(@NotNull String dialog, @NotNull String name) {
            return this.dialog.equals(dialog) && this.name.equals(name);
        }
    }

    private final List<Entry<CanvasClick>> clicks = new CopyOnWriteArrayList<>();
    private final List<Entry<CanvasChange>> changes = new CopyOnWriteArrayList<>();
    private final List<Entry<DialogResponse>> responses = new CopyOnWriteArrayList<>();

    /**
     * @param plugin the plugin
     * @return the handlers of the plugin
     */
    public @NotNull DialogHandlers of(@NotNull Plugin plugin) {
        return new PluginHandlers(plugin);
    }

    /**
     * @param plugin the plugin registering a handler
     * @param dialog a dialog name, relative to the plugin without {@code <plugin>:}
     * @return the full name, lowercased
     */
    static @NotNull String dialogKey(@NotNull Plugin plugin, @NotNull String dialog) {
        String name = dialog.indexOf(':') < 0 ? plugin.getName() + ":" + dialog : dialog;
        return normalize(name);
    }

    private static @NotNull String normalize(@NotNull String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * @param dialog  the full name of a dialog
     * @param element the name of an element
     * @return true when a click handler is registered for the element
     */
    public boolean hasClick(@NotNull String dialog, @NotNull String element) {
        String dialogKey = normalize(dialog);
        String elementKey = normalize(element);
        for (Entry<CanvasClick> entry : this.clicks) {
            if (entry.matches(dialogKey, elementKey)) return true;
        }
        return false;
    }

    /**
     * Runs the click handlers of the element clicked.
     */
    public void click(@NotNull CanvasClick click) {
        run(this.clicks, click, click.element(), "click");
    }

    /**
     * Runs the change handlers of the key changed.
     */
    public void change(@NotNull CanvasChange change) {
        run(this.changes, change, change.key(), "change");
    }

    /**
     * Runs the response handlers of the button clicked.
     */
    public void response(@NotNull DialogResponse response) {
        run(this.responses, response, response.button(), "response");
    }

    private static <T extends DialogInteraction> void run(@NotNull List<Entry<T>> entries, @NotNull T interaction, @NotNull String name, @NotNull String kind) {
        String dialogKey = normalize(interaction.dialogName());
        String nameKey = normalize(name);
        for (Entry<T> entry : entries) {
            if (!entry.matches(dialogKey, nameKey)) continue;
            try {
                entry.handler().accept(interaction);
            } catch (RuntimeException exception) {
                Logger.info("A " + kind + " handler of " + entry.plugin().getName() + " for " + interaction.dialogName() + " / " + name + " failed: "
                        + exception, Logger.LogType.ERROR);
                Logger.error(exception);
            }
        }
    }

    /**
     * Removes every handler of a plugin.
     */
    public void remove(@NotNull Plugin plugin) {
        this.clicks.removeIf(entry -> entry.plugin().equals(plugin));
        this.changes.removeIf(entry -> entry.plugin().equals(plugin));
        this.responses.removeIf(entry -> entry.plugin().equals(plugin));
    }

    private final class PluginHandlers implements DialogHandlers {

        private final Plugin plugin;

        private PluginHandlers(@NotNull Plugin plugin) {
            this.plugin = Objects.requireNonNull(plugin, "plugin");
        }

        private <T> @NotNull Entry<T> entry(@NotNull String dialog, @NotNull String name, @NotNull Consumer<T> handler) {
            return new Entry<>(this.plugin, dialogKey(this.plugin, dialog), normalize(name), Objects.requireNonNull(handler, "handler"));
        }

        @Override
        public @NotNull DialogHandlers onClick(@NotNull String dialog, @NotNull String element, @NotNull Consumer<CanvasClick> handler) {
            DialogHandlerRegistry.this.clicks.add(this.entry(dialog, element, handler));
            return this;
        }

        @Override
        public @NotNull DialogHandlers onChange(@NotNull String dialog, @NotNull String key, @NotNull Consumer<CanvasChange> handler) {
            DialogHandlerRegistry.this.changes.add(this.entry(dialog, key, handler));
            return this;
        }

        @Override
        public @NotNull DialogHandlers onResponse(@NotNull String dialog, @NotNull String button, @NotNull Consumer<DialogResponse> handler) {
            DialogHandlerRegistry.this.responses.add(this.entry(dialog, button, handler));
            return this;
        }

        @Override
        public void clear() {
            DialogHandlerRegistry.this.remove(this.plugin);
        }
    }
}
