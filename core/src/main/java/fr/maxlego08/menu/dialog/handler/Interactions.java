package fr.maxlego08.menu.dialog.handler;

import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.dialog.handler.CanvasChange;
import fr.maxlego08.menu.api.dialog.handler.CanvasClick;
import fr.maxlego08.menu.api.dialog.handler.DialogInteraction;
import fr.maxlego08.menu.api.dialog.handler.DialogResponse;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.open.OpenData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * The clicks, changes and answers handed to events and handlers.
 */
public final class Interactions {

    private Interactions() {
    }

    /**
     * What every interaction knows.
     *
     * @param player     the player
     * @param dialog     the dialog
     * @param dialogName its full name
     * @param data       its open data
     * @param state      reads a value of its canvas state
     */
    public record Origin(@NotNull Player player, @NotNull DialogInventory dialog, @NotNull String dialogName, @NotNull OpenData data,
                         @NotNull UnaryOperator<String> state) {
    }

    private abstract static class Base implements DialogInteraction {

        private final Origin origin;

        Base(@NotNull Origin origin) {
            this.origin = origin;
        }

        @Override
        public @NotNull Player player() {
            return this.origin.player();
        }

        @Override
        public @NotNull DialogInventory dialog() {
            return this.origin.dialog();
        }

        @Override
        public @NotNull String dialogName() {
            return this.origin.dialogName();
        }

        @Override
        public @NotNull OpenData data() {
            return this.origin.data();
        }

        @Override
        public @Nullable String state(@NotNull String key) {
            return this.origin.state().apply(key);
        }
    }

    /**
     * A click on an element of a canvas.
     */
    public static final class Click extends Base implements CanvasClick {

        private final String element;
        private final String list;
        private final CanvasEntry entry;
        private boolean cancelled;
        private boolean refresh;

        public Click(@NotNull Origin origin, @NotNull String element, @Nullable String list, @Nullable CanvasEntry entry) {
            super(origin);
            this.element = element;
            this.list = list;
            this.entry = entry;
        }

        @Override
        public @NotNull String element() {
            return this.element;
        }

        @Override
        public @NotNull Optional<String> list() {
            return Optional.ofNullable(this.list);
        }

        @Override
        public @NotNull Optional<CanvasEntry> entry() {
            return Optional.ofNullable(this.entry);
        }

        @Override
        public void cancel() {
            this.cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return this.cancelled;
        }

        @Override
        public void refresh() {
            this.refresh = true;
        }

        /**
         * @return true when a handler asked to draw the dialog again
         */
        public boolean isRefreshRequested() {
            return this.refresh;
        }
    }

    /**
     * A change of a value of the canvas state.
     */
    public static final class Change extends Base implements CanvasChange {

        private final String element;
        private final String key;
        private final String previous;
        private final String value;
        private boolean rejected;

        public Change(@NotNull Origin origin, @Nullable String element, @NotNull String key, @Nullable String previous, @Nullable String value) {
            super(origin);
            this.element = element;
            this.key = key;
            this.previous = previous;
            this.value = value;
        }

        @Override
        public @NotNull Optional<String> element() {
            return Optional.ofNullable(this.element);
        }

        @Override
        public @NotNull String key() {
            return this.key;
        }

        @Override
        public @Nullable String previous() {
            return this.previous;
        }

        @Override
        public @Nullable String value() {
            return this.value;
        }

        @Override
        public void reject() {
            this.rejected = true;
        }

        @Override
        public boolean isRejected() {
            return this.rejected;
        }
    }

    /**
     * An answer to a dialog.
     */
    public static final class Response extends Base implements DialogResponse {

        private final String button;
        private final Map<String, String> inputs;
        private boolean cancelled;

        public Response(@NotNull Origin origin, @NotNull String button, @NotNull Map<String, String> inputs) {
            super(origin);
            this.button = button;
            this.inputs = Map.copyOf(inputs);
        }

        @Override
        public @NotNull String button() {
            return this.button;
        }

        @Override
        public @NotNull Map<String, String> inputs() {
            return this.inputs;
        }

        @Override
        public void cancel() {
            this.cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return this.cancelled;
        }
    }
}
