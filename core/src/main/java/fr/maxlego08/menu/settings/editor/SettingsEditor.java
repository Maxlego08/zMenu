package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsCommitStatus;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.settings.SettingsSnapshot;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The in-game settings editor: a home page with the categories, a page per category (paged), a review of the pending
 * changes and the outcome of applying them. Pending changes are kept per player while they move between pages, until
 * they apply, discard or close the editor, or leave the server.
 * <p>
 * What a player sees and may change follows {@link SettingsService#canView} and {@link SettingsService#canEdit}; the
 * commit checks the permissions again.
 */
public final class SettingsEditor {

    static final int PAGE_SIZE = 8;
    private static final int MAX_FILE_PROBLEMS = 5;

    private final SettingsService service;
    private final SettingsPageView view;
    private final BiConsumer<Player, Runnable> playerThread;
    private final String reloadPermission;
    private final Consumer<Player> reload;
    private final Map<UUID, SettingsSession> sessions = new ConcurrentHashMap<>();

    /**
     * @param service          checks the permissions
     * @param view             shows the pages
     * @param playerThread     runs a task on the thread of a player
     * @param reloadPermission the permission of the reload offered after a change that needs one
     * @param reload           reloads the plugin for a player
     */
    public SettingsEditor(@NotNull SettingsService service, @NotNull SettingsPageView view, @NotNull BiConsumer<Player, Runnable> playerThread,
                          @NotNull String reloadPermission, @NotNull Consumer<Player> reload) {
        this.service = service;
        this.view = view;
        this.playerThread = playerThread;
        this.reloadPermission = reloadPermission;
        this.reload = reload;
    }

    /**
     * @param player   a player
     * @param settings some settings
     * @return whether the player may see at least one setting
     */
    public boolean canOpen(@NotNull Player player, @NotNull Settings settings) {
        return !this.sections(player, settings).isEmpty();
    }

    /**
     * Opens the editor, on the page of a category when it is given and visible. A player who left the editor of the
     * same settings without applying finds their pending changes again.
     *
     * @param player   the player
     * @param settings the settings
     * @param category the category to open, or null for the home page
     * @return false when the player may see none of the settings
     */
    public boolean open(@NotNull Player player, @NotNull Settings settings, @Nullable SettingCategory category) {
        if (!this.canOpen(player, settings)) {
            return false;
        }
        SettingsSession session = this.sessions.compute(player.getUniqueId(),
                (uuid, current) -> current != null && current.settings == settings ? current : new SettingsSession(settings));
        if (category != null && this.sections(player, settings).contains(new Section(category))) {
            this.showSection(player, session, new Section(category), 0);
        } else {
            this.showHome(player, session);
        }
        return true;
    }

    /**
     * Forgets the pending changes of a player.
     *
     * @param player the player
     */
    public void forget(@NotNull UUID player) {
        this.sessions.remove(player);
    }

    private record Section(@Nullable SettingCategory category) {

        String label() {
            return this.category == null ? "Other" : this.category.label();
        }
    }

    private List<Section> sections(Player player, Settings settings) {
        List<Section> sections = new ArrayList<>();
        for (SettingCategory category : settings.schema().categories()) {
            sections.add(new Section(category));
        }
        sections.add(new Section(null));
        SettingsSnapshot values = this.sessions.containsKey(player.getUniqueId()) && this.sessions.get(player.getUniqueId()).settings == settings
                ? this.sessions.get(player.getUniqueId()).transaction.pending() : settings.snapshot();
        sections.removeIf(section -> !this.service.canView(player, settings, section.category())
                || settings.schema().settings(section.category()).stream().noneMatch(setting -> setting.isVisible(values)));
        return sections;
    }

    private List<Setting<?>> visibleSettings(SettingsSession session, Section section) {
        SettingsSnapshot pending = session.transaction.pending();
        return session.settings.schema().settings(section.category()).stream().filter(setting -> setting.isVisible(pending)).toList();
    }

    private static String escape(String text) {
        return MiniMessage.miniMessage().escapeTags(text);
    }

    private static <T> String formatted(Setting<T> setting, Object value) {
        @SuppressWarnings("unchecked") T typed = (T) value;
        return escape(setting.format(typed).replace("\n", ", "));
    }

    private void showHome(Player player, SettingsSession session) {
        Settings settings = session.settings;
        List<SettingChange<?>> changes = session.transaction.changes();
        List<String> body = new ArrayList<>();
        body.add("<gray>File: <white>" + escape(settings.plugin().getName() + "/" + settings.schema().file()));
        if (!changes.isEmpty()) {
            body.add("<aqua>" + changes.size() + " pending change" + (changes.size() > 1 ? "s" : "") + ", not applied yet.");
        }
        List<SettingProblem> problems = settings.problems();
        if (!problems.isEmpty()) {
            body.add("<gold>" + problems.size() + " problem" + (problems.size() > 1 ? "s" : "") + " in the file:");
            problems.stream().limit(MAX_FILE_PROBLEMS).forEach(problem -> body.add("<gold> - " + escape(problem.toString())));
            if (problems.size() > MAX_FILE_PROBLEMS) {
                body.add("<gold> - and " + (problems.size() - MAX_FILE_PROBLEMS) + " more, see the console");
            }
        }

        List<SettingsPage.Button> buttons = new ArrayList<>();
        for (Section section : this.sections(player, settings)) {
            long pending = changes.stream().filter(change -> change.setting().category() == section.category()).count();
            String description = section.category() == null ? null : section.category().description();
            buttons.add(new SettingsPage.Button(section.label() + (pending > 0 ? " <aqua>(" + pending + ")" : ""), description,
                    (clicker, values) -> this.showSection(clicker, session, section, 0)));
        }
        if (!changes.isEmpty()) {
            buttons.add(new SettingsPage.Button("<green>Review changes (" + changes.size() + ")", "See and apply the pending changes",
                    (clicker, values) -> this.showReview(clicker, session)));
        }
        SettingsPage.Button close = new SettingsPage.Button("Close", changes.isEmpty() ? null : "Pending changes are kept until you leave the server",
                (clicker, values) -> {
                });
        this.view.show(player, new SettingsPage(settings.schema().title(), body, List.of(), buttons, close, 2));
    }

    private void showSection(Player player, SettingsSession session, Section section, int requestedPage) {
        List<Setting<?>> visible = this.visibleSettings(session, section);
        int pages = Math.max(1, (visible.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int page = Math.clamp(requestedPage, 0, pages - 1);
        List<Setting<?>> shown = visible.subList(page * PAGE_SIZE, Math.min(visible.size(), (page + 1) * PAGE_SIZE));

        List<String> body = new ArrayList<>();
        if (section.category() != null && section.category().description() != null) {
            body.add(section.category().description());
        }
        int helpLine = body.size();
        Map<String, SettingInput> inputs = new LinkedHashMap<>();
        Map<String, Setting<?>> inputSettings = new LinkedHashMap<>();
        for (Setting<?> setting : shown) {
            boolean editable = this.service.canEdit(player, session.settings, setting);
            body.addAll(this.bodyLines(session, setting, editable));
            if (editable) {
                String key = "s" + inputs.size();
                inputs.put(key, input(key, setting, session, this.label(session, setting), this.tooltip(session, setting)));
                inputSettings.put(key, setting);
            }
        }

        if (!inputs.isEmpty()) {
            body.add(helpLine, "<dark_gray>Hover the name of a setting for what it does.");
        }

        List<SettingsPage.Button> buttons = new ArrayList<>();
        if (page > 0) {
            buttons.add(new SettingsPage.Button("◀ Previous", null,
                    (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showSection(clicker, session, section, page - 1))));
        }
        if (page < pages - 1) {
            buttons.add(new SettingsPage.Button("Next ▶", null,
                    (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showSection(clicker, session, section, page + 1))));
        }
        if (!inputSettings.isEmpty()) {
            buttons.add(new SettingsPage.Button("<yellow>Reset to defaults", "Puts the settings of this page back to their default value",
                    (clicker, values) -> {
                        for (Setting<?> setting : inputSettings.values()) {
                            session.transaction.reset(setting);
                            session.clear(setting);
                        }
                        this.showSection(clicker, session, section, page);
                    }));
        }
        buttons.add(new SettingsPage.Button("<green>Review changes", "See and apply the pending changes",
                (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showReview(clicker, session))));
        SettingsPage.Button back = new SettingsPage.Button("Back", "Keeps your changes as pending",
                (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showHome(clicker, session)));

        String title = session.settings.schema().title() + " <dark_gray>›</dark_gray> " + section.label() + (pages > 1 ? " <gray>" + (page + 1) + "/" + pages : "");
        this.view.show(player, new SettingsPage(title, body, List.copyOf(inputs.values()), buttons, back, 2));
    }

    private static <T> SettingInput input(String key, Setting<T> setting, SettingsSession session, String label, String tooltip) {
        return SettingInputs.input(key, setting, session.transaction.pending().get(setting), session.typed.get(setting), label, tooltip);
    }

    private static String badges(SettingsSession session, Setting<?> setting) {
        StringBuilder badges = new StringBuilder();
        if (session.transaction.changes().stream().anyMatch(change -> change.setting() == setting)) badges.append(" <aqua>[changed]</aqua>");
        if (setting.applyMode() == ApplyMode.RELOAD) badges.append(" <gold>[reload]</gold>");
        if (setting.applyMode() == ApplyMode.RESTART) badges.append(" <red>[restart]</red>");
        return badges.toString();
    }

    private static List<String> fileProblems(SettingsSession session, Setting<?> setting) {
        return session.settings.problems().stream().filter(problem -> problem.setting() == setting).map(SettingProblem::message).toList();
    }

    /**
     * The label next to the input: the name, its badges, and its first problem, so what matters stays next to the
     * input (dialogs show every text line above every input).
     */
    private String label(SettingsSession session, Setting<?> setting) {
        StringBuilder label = new StringBuilder("<white>").append(setting.label()).append("</white>").append(badges(session, setting));
        List<String> errors = session.errors.getOrDefault(setting, List.of());
        List<String> fileProblems = fileProblems(session, setting);
        if (!errors.isEmpty()) {
            label.append(" <red>✘ ").append(escape(errors.getFirst())).append("</red>");
        } else if (!fileProblems.isEmpty()) {
            label.append(" <gold>⚠ in the file: ").append(escape(fileProblems.getFirst())).append("</gold>");
        }
        return label.toString();
    }

    private String tooltip(SettingsSession session, Setting<?> setting) {
        List<String> lines = new ArrayList<>();
        lines.add("<white>" + setting.label());
        if (setting.description() != null) lines.add(setting.description());
        String hint = SettingInputs.hint(setting);
        if (hint != null) lines.add("<gray>" + escape(hint));
        for (String error : session.errors.getOrDefault(setting, List.of())) lines.add("<red>✘ " + escape(error));
        for (String problem : fileProblems(session, setting)) lines.add("<gold>⚠ In the file: " + escape(problem));
        if (setting.applyMode() == ApplyMode.RELOAD) lines.add("<gold>Takes effect after /zm reload.");
        if (setting.applyMode() == ApplyMode.RESTART) lines.add("<red>Takes effect after a restart.");
        lines.add("<dark_gray>" + escape(setting.path()) + ", default " + formatted(setting, setting.defaultValue()));
        return String.join("\n", lines);
    }

    /**
     * The lines above the inputs, for the settings the player may only read; the others have their name, status and
     * problem in the label of their input and the details in its hover.
     */
    private List<String> bodyLines(SettingsSession session, Setting<?> setting, boolean editable) {
        if (editable) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        lines.add("<white>" + setting.label() + "</white>" + badges(session, setting) + " <dark_gray>[locked]</dark_gray> <gray>"
                + formatted(setting, session.transaction.pending().get(setting)));
        if (setting.isSensitive()) lines.add("<dark_gray>Sensitive: change it in the file or from the console.");
        return lines;
    }

    private void readThen(Player player, SettingsSession session, Section section, int page, Map<String, SettingInput> inputs,
                          Map<String, Setting<?>> inputSettings, InputValues values, Runnable next) {
        boolean valid = true;
        for (Map.Entry<String, SettingInput> entry : inputs.entrySet()) {
            Setting<?> setting = inputSettings.get(entry.getKey());
            if (!read(session, setting, entry.getValue(), values)) {
                valid = false;
            }
        }
        if (valid) {
            next.run();
        } else {
            this.showSection(player, session, section, page);
        }
    }

    private static <T> boolean read(SettingsSession session, Setting<T> setting, SettingInput input, InputValues values) {
        SettingResult<T> result = SettingInputs.read(setting, input, values);
        if (result.isSuccess()) {
            session.transaction.set(setting, result.value());
            session.clear(setting);
            return true;
        }
        session.errors.put(setting, result.problems());
        String typed = SettingInputs.typed(input, values);
        if (typed != null) {
            session.typed.put(setting, typed);
        }
        return false;
    }

    private void showReview(Player player, SettingsSession session) {
        List<SettingChange<?>> changes = session.transaction.changes();
        List<String> body = new ArrayList<>();
        if (changes.isEmpty()) {
            body.add("<gray>No pending change.");
        }
        for (SettingChange<?> change : changes) {
            Setting<?> setting = change.setting();
            StringBuilder line = new StringBuilder("<white>").append(setting.label()).append("</white> <dark_gray>").append(escape(setting.path()))
                    .append("</dark_gray>: <red>").append(formatted(setting, change.oldValue())).append("</red> → <green>")
                    .append(formatted(setting, change.newValue())).append("</green>");
            if (setting.applyMode() == ApplyMode.RELOAD) line.append(" <gold>[reload]</gold>");
            if (setting.applyMode() == ApplyMode.RESTART) line.append(" <red>[restart]</red>");
            if (!this.service.canEdit(player, session.settings, setting)) line.append(" <red>[not allowed]</red>");
            body.add(line.toString());
            for (String error : session.errors.getOrDefault(setting, List.of())) {
                body.add("<red>✘ " + escape(error));
            }
        }
        List<SettingsPage.Button> buttons = new ArrayList<>();
        if (!changes.isEmpty()) {
            buttons.add(new SettingsPage.Button("<green>Apply", "Writes the changes in the file and applies them",
                    (clicker, values) -> this.apply(clicker, session)));
            buttons.add(new SettingsPage.Button("<red>Discard all", "Forgets every pending change",
                    (clicker, values) -> {
                        session.restart();
                        this.showHome(clicker, session);
                    }));
        }
        SettingsPage.Button back = new SettingsPage.Button("Back", null, (clicker, values) -> this.showHome(clicker, session));
        this.view.show(player, new SettingsPage(session.settings.schema().title() + " <dark_gray>›</dark_gray> Review", body, List.of(), buttons, back, 2));
    }

    private void apply(Player player, SettingsSession session) {
        SettingsTransaction transaction = session.transaction;
        transaction.commit(player).whenComplete((result, error) -> this.playerThread.accept(player, () -> {
            if (error != null) {
                this.showResult(player, session, new SettingsCommitResult(SettingsCommitStatus.FAILED,
                        transaction.changes(), Map.of(), "The change failed: " + error.getMessage()));
            } else {
                this.showResult(player, session, result);
            }
        }));
    }

    private void showResult(Player player, SettingsSession session, SettingsCommitResult result) {
        List<String> body = new ArrayList<>();
        List<SettingsPage.Button> buttons = new ArrayList<>();
        SettingsPage.Button back = new SettingsPage.Button("Back", null, (clicker, values) -> this.showHome(clicker, session));
        switch (result.status()) {
            case APPLIED -> {
                body.add("<green>" + result.changes().size() + " setting" + (result.changes().size() > 1 ? "s" : "") + " saved to the file.");
                boolean needsReload = false;
                for (SettingChange<?> change : result.pendingEffect()) {
                    boolean restart = change.setting().applyMode() == ApplyMode.RESTART;
                    needsReload |= !restart;
                    body.add((restart ? "<red>" : "<gold>") + change.setting().label() + ": takes effect after " + (restart ? "a restart." : "a reload."));
                }
                session.restart();
                if (needsReload && player.hasPermission(this.reloadPermission)) {
                    buttons.add(new SettingsPage.Button("<gold>Reload now", null, (clicker, values) -> this.reload.accept(clicker)));
                }
                buttons.add(new SettingsPage.Button("Back to the settings", null, (clicker, values) -> this.showHome(clicker, session)));
                back = new SettingsPage.Button("Close", null, (clicker, values) -> this.forget(clicker.getUniqueId()));
            }
            case NO_CHANGES -> {
                this.showHome(player, session);
                return;
            }
            case INVALID, DENIED -> {
                session.errors.putAll(result.problems());
                body.add("<red>" + escape(String.valueOf(result.message())));
                buttons.add(new SettingsPage.Button("Back to the review", null, (clicker, values) -> this.showReview(clicker, session)));
            }
            case CONFLICT -> {
                body.add("<red>" + escape(String.valueOf(result.message())));
                body.add("<gray>Your changes are kept: read the file again, then review them against the current values.");
                buttons.add(new SettingsPage.Button("<yellow>Read the file and review", null, (clicker, values) -> {
                    session.settings.reload();
                    this.rebase(session);
                    this.showReview(clicker, session);
                }));
            }
            case CANCELLED, FAILED -> {
                body.add("<red>" + escape(String.valueOf(result.message())));
                buttons.add(new SettingsPage.Button("Back to the review", null, (clicker, values) -> this.showReview(clicker, session)));
            }
        }
        this.view.show(player, new SettingsPage(session.settings.schema().title(), body, List.of(), buttons, back, 1));
    }

    private void rebase(SettingsSession session) {
        List<SettingChange<?>> changes = session.transaction.changes();
        session.transaction = session.settings.edit();
        for (SettingChange<?> change : changes) {
            reapply(session.transaction, change);
        }
    }

    private static <T> void reapply(SettingsTransaction transaction, SettingChange<T> change) {
        transaction.set(change.setting(), change.newValue());
    }
}
