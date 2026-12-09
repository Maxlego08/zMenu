package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsCommitStatus;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.settings.SettingsSnapshot;
import fr.maxlego08.menu.api.settings.SettingsTexts;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.common.utils.Message;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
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
import java.util.function.ToIntFunction;


/**
 * The in-game settings editor: a home page with the categories, a page per category (paged), a review of the pending
 * changes and the outcome of applying them. Pending changes are kept per player while they move between pages, until
 * they apply, discard or close the editor, or leave the server.
 * <p>
 * What a player sees and may change follows {@link SettingsService#canView} and {@link SettingsService#canEdit}; the
 * commit checks the permissions again. The texts of the editor are the compiled templates of {@code messages.yml}
 * ({@link Message}), the texts of the settings and their problems come from {@link SettingsService#texts()}. Values
 * from players and files are values of the templates, shown as written.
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
    private volatile ToIntFunction<Setting<?>> menuOverrides = setting -> 0;

    /**
     * @param service          checks the permissions and gives the texts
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
     * @param menuOverrides how many menus change a setting in their {@code settings} section, shown with the settings
     *                      menus may change
     */
    public void setMenuOverrides(@NotNull ToIntFunction<Setting<?>> menuOverrides) {
        this.menuOverrides = menuOverrides;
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
    }

    private SettingsTexts texts() {
        return this.service.texts();
    }

    private Component problem(SettingMessage message, Player player) {
        return this.texts().render(message, player);
    }

    private List<Section> sections(Player player, Settings settings) {
        List<Section> sections = new ArrayList<>();
        for (SettingCategory category : settings.schema().categories()) {
            sections.add(new Section(category));
        }
        sections.add(new Section(null));
        SettingsSession current = this.sessions.get(player.getUniqueId());
        SettingsSnapshot values = current != null && current.settings == settings ? current.transaction.pending() : settings.snapshot();
        sections.removeIf(section -> !this.service.canView(player, settings, section.category())
                || settings.schema().settings(section.category()).stream().noneMatch(setting -> setting.isVisible(values)));
        return sections;
    }

    private List<Setting<?>> visibleSettings(SettingsSession session, Section section) {
        SettingsSnapshot pending = session.transaction.pending();
        return session.settings.schema().settings(section.category()).stream().filter(setting -> setting.isVisible(pending)).toList();
    }

    private static <T> String shown(Setting<T> setting, Object value) {
        @SuppressWarnings("unchecked") T typed = (T) value;
        return setting.format(typed).replace("\n", ", ");
    }

    private String label(SettingsSession session, Setting<?> setting) {
        return this.texts().label(session.settings, setting);
    }

    private Component title(SettingsSession session) {
        return MessageUtils.format(this.texts().title(session.settings));
    }

    private void showHome(Player player, SettingsSession session) {
        Settings settings = session.settings;
        List<SettingChange<?>> changes = session.transaction.changes();
        List<Component> body = new ArrayList<>();
        body.add(MessageUtils.component(Message.SETTINGS_EDITOR_FILE, new Placeholders().withRaw("file", settings.plugin().getName() + "/" + settings.schema().file()), player));
        if (!changes.isEmpty()) {
            body.add(MessageUtils.component(Message.SETTINGS_EDITOR_PENDING, new Placeholders().withNumber("count", changes.size()), player));
        }
        List<SettingProblem> problems = settings.problems();
        if (!problems.isEmpty()) {
            body.add(MessageUtils.component(Message.SETTINGS_EDITOR_FILE_PROBLEMS, new Placeholders().withNumber("count", problems.size()), player));
            problems.stream().limit(MAX_FILE_PROBLEMS).forEach(problem -> body.add(MessageUtils.component(Message.SETTINGS_EDITOR_FILE_PROBLEM, new Placeholders().withComponent("problem", problem.setting() == null ? this.problem(problem.message(), player)
                            : Component.text(problem.setting().path() + ": ").append(this.problem(problem.message(), player))), player)));
            if (problems.size() > MAX_FILE_PROBLEMS) {
                body.add(MessageUtils.component(Message.SETTINGS_EDITOR_FILE_PROBLEMS_MORE, new Placeholders().withNumber("count", problems.size() - MAX_FILE_PROBLEMS), player));
            }
        }

        List<SettingsPage.Button> buttons = new ArrayList<>();
        for (Section section : this.sections(player, settings)) {
            long pending = changes.stream().filter(change -> change.setting().category() == section.category()).count();
            String label = this.texts().label(settings, section.category());
            Component buttonLabel = pending > 0 ? MessageUtils.component(Message.SETTINGS_EDITOR_CATEGORY_PENDING, new Placeholders().withFormatted("label", label).withNumber("count", pending), player)
                    : MessageUtils.format(label);
            String description = this.texts().description(settings, section.category());
            buttons.add(new SettingsPage.Button(buttonLabel, description == null ? null : MessageUtils.format(description),
                    (clicker, values) -> this.showSection(clicker, session, section, 0)));
        }
        if (!changes.isEmpty()) {
            buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_REVIEW_COUNT, new Placeholders().withNumber("count", changes.size()), player),
                    MessageUtils.component(Message.SETTINGS_EDITOR_REVIEW_TOOLTIP, new Placeholders(), player), (clicker, values) -> this.showReview(clicker, session)));
        }
        SettingsPage.Button close = new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_CLOSE, new Placeholders(), player),
                changes.isEmpty() ? null : MessageUtils.component(Message.SETTINGS_EDITOR_CLOSE_TOOLTIP, new Placeholders(), player), (clicker, values) -> {
        });
        this.view.show(player, new SettingsPage(this.title(session), body, List.of(), buttons, close, 2));
    }

    private void showSection(Player player, SettingsSession session, Section section, int requestedPage) {
        List<Setting<?>> visible = this.visibleSettings(session, section);
        int pages = Math.max(1, (visible.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int page = Math.clamp(requestedPage, 0, pages - 1);
        List<Setting<?>> shown = visible.subList(page * PAGE_SIZE, Math.min(visible.size(), (page + 1) * PAGE_SIZE));

        List<Component> body = new ArrayList<>();
        String description = this.texts().description(session.settings, section.category());
        if (description != null) {
            body.add(MessageUtils.format(description));
        }
        int helpLine = body.size();
        Map<String, SettingInput> inputs = new LinkedHashMap<>();
        Map<String, Setting<?>> inputSettings = new LinkedHashMap<>();
        for (Setting<?> setting : shown) {
            boolean editable = this.service.canEdit(player, session.settings, setting);
            if (editable) {
                String key = "s" + inputs.size();
                inputs.put(key, this.input(key, setting, session, player));
                inputSettings.put(key, setting);
            } else {
                body.addAll(this.lockedLines(session, setting, player));
            }
        }
        if (!inputs.isEmpty()) {
            body.add(helpLine, MessageUtils.component(Message.SETTINGS_EDITOR_HOVER_HINT, new Placeholders(), player));
        }

        List<SettingsPage.Button> buttons = new ArrayList<>();
        if (page > 0) {
            buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_PREVIOUS, new Placeholders(), player), null,
                    (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showSection(clicker, session, section, page - 1))));
        }
        if (page < pages - 1) {
            buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_NEXT, new Placeholders(), player), null,
                    (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showSection(clicker, session, section, page + 1))));
        }
        if (!inputSettings.isEmpty()) {
            buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_RESET, new Placeholders(), player), MessageUtils.component(Message.SETTINGS_EDITOR_RESET_TOOLTIP, new Placeholders(), player),
                    (clicker, values) -> {
                        for (Setting<?> setting : inputSettings.values()) {
                            session.transaction.reset(setting);
                            session.clear(setting);
                        }
                        this.showSection(clicker, session, section, page);
                    }));
        }
        buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_REVIEW, new Placeholders(), player), MessageUtils.component(Message.SETTINGS_EDITOR_REVIEW_TOOLTIP, new Placeholders(), player),
                (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showReview(clicker, session))));
        SettingsPage.Button back = new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_BACK, new Placeholders(), player), MessageUtils.component(Message.SETTINGS_EDITOR_BACK_TOOLTIP, new Placeholders(), player),
                (clicker, values) -> this.readThen(clicker, session, section, page, inputs, inputSettings, values, () -> this.showHome(clicker, session)));

        Component title = MessageUtils.component(Message.SETTINGS_EDITOR_PAGE_TITLE, new Placeholders().withComponent("title", this.title(session)).withFormatted("category", this.texts().label(session.settings, section.category())), player);
        if (pages > 1) {
            title = MessageUtils.component(Message.SETTINGS_EDITOR_PAGE_NUMBER, new Placeholders().withComponent("title", title).withNumber("page", page + 1).withNumber("pages", pages), player);
        }
        this.view.show(player, new SettingsPage(title, body, List.copyOf(inputs.values()), buttons, back, 2));
    }

    private <T> SettingInput input(String key, Setting<T> setting, SettingsSession session, Player player) {
        return SettingInputs.input(key, setting, session.transaction.pending().get(setting), session.typed.get(setting),
                this.inputLabel(session, setting, player), this.tooltip(session, setting, player),
                choice -> MessageUtils.format(this.texts().choice(session.settings, setting, choice)));
    }

    private static Component badges(SettingsSession session, Setting<?> setting, Player player) {
        Component badges = Component.empty();
        if (session.transaction.changes().stream().anyMatch(change -> change.setting() == setting)) {
            badges = badges.append(MessageUtils.component(Message.SETTINGS_EDITOR_CHANGED, new Placeholders(), player));
        }
        return badges.append(applyBadge(setting, player));
    }

    private static Component applyBadge(Setting<?> setting, Player player) {
        return switch (setting.applyMode()) {
            case LIVE -> Component.empty();
            case RELOAD -> MessageUtils.component(Message.SETTINGS_EDITOR_RELOAD, new Placeholders(), player);
            case RESTART -> MessageUtils.component(Message.SETTINGS_EDITOR_RESTART, new Placeholders(), player);
        };
    }

    private static List<SettingMessage> fileProblems(SettingsSession session, Setting<?> setting) {
        return session.settings.problems().stream().filter(problem -> problem.setting() == setting).map(SettingProblem::message).toList();
    }

    /**
     * The label next to the input: the name, its badges, and its first problem, so what matters stays next to the
     * input (dialogs show every text line above every input).
     */
    private Component inputLabel(SettingsSession session, Setting<?> setting, Player player) {
        Component label = MessageUtils.component(Message.SETTINGS_EDITOR_LABEL, new Placeholders().withFormatted("label", this.label(session, setting)).withComponent("badges", badges(session, setting, player)), player);
        List<SettingMessage> errors = session.errors.getOrDefault(setting, List.of());
        List<SettingMessage> fileProblems = fileProblems(session, setting);
        if (!errors.isEmpty()) {
            label = label.append(MessageUtils.component(Message.SETTINGS_EDITOR_LABEL_ERROR, new Placeholders().withComponent("problem", this.problem(errors.getFirst(), player)), player));
        } else if (!fileProblems.isEmpty()) {
            label = label.append(MessageUtils.component(Message.SETTINGS_EDITOR_LABEL_FILE_PROBLEM, new Placeholders().withComponent("problem", this.problem(fileProblems.getFirst(), player)), player));
        }
        return label;
    }

    private Component tooltip(SettingsSession session, Setting<?> setting, Player player) {
        List<Component> lines = new ArrayList<>();
        lines.add(MessageUtils.format("<white>" + this.texts().label(session.settings, setting)));
        String description = this.texts().description(session.settings, setting);
        if (description != null) lines.add(MessageUtils.format(description));
        SettingMessage hint = SettingInputs.hint(setting);
        if (hint != null) lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_HINT, new Placeholders().withComponent("hint", this.problem(hint, player)), player));
        for (SettingMessage error : session.errors.getOrDefault(setting, List.of())) {
            lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_ERROR, new Placeholders().withComponent("problem", this.problem(error, player)), player));
        }
        for (SettingMessage problem : fileProblems(session, setting)) {
            lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_FILE_PROBLEM, new Placeholders().withComponent("problem", this.problem(problem, player)), player));
        }
        if (setting.applyMode() == ApplyMode.RELOAD) lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_RELOAD, new Placeholders(), player));
        if (setting.applyMode() == ApplyMode.RESTART) lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_RESTART, new Placeholders(), player));
        if (setting.isMenuOverridable()) {
            lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_MENUS, new Placeholders().withRaw("count", String.valueOf(this.menuOverrides.applyAsInt(setting))), player));
        }
        lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_PATH, new Placeholders().withRaw("path", setting.path()).withRaw("default", shown(setting, setting.defaultValue())), player));
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    /**
     * The lines above the inputs, for a setting the player may only read; the others have their name, status and
     * problem in the label of their input and the details in its hover.
     */
    private List<Component> lockedLines(SettingsSession session, Setting<?> setting, Player player) {
        List<Component> lines = new ArrayList<>();
        lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_LOCKED, new Placeholders().withFormatted("label", this.label(session, setting)).withComponent("badges", badges(session, setting, player)).withRaw("value", shown(setting, session.transaction.pending().get(setting))), player));
        if (setting.isSensitive()) lines.add(MessageUtils.component(Message.SETTINGS_EDITOR_SENSITIVE, new Placeholders(), player));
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
        List<Component> body = new ArrayList<>();
        if (changes.isEmpty()) {
            body.add(MessageUtils.component(Message.SETTINGS_EDITOR_NO_CHANGE, new Placeholders(), player));
        }
        for (SettingChange<?> change : changes) {
            Setting<?> setting = change.setting();
            Component badges = applyBadge(setting, player);
            if (!this.service.canEdit(player, session.settings, setting)) {
                badges = badges.append(MessageUtils.component(Message.SETTINGS_EDITOR_NOT_ALLOWED, new Placeholders(), player));
            }
            body.add(MessageUtils.component(Message.SETTINGS_EDITOR_CHANGE, new Placeholders().withFormatted("label", this.label(session, setting)).withRaw("path", setting.path()).withRaw("old", shown(setting, change.oldValue())).withRaw("new", shown(setting, change.newValue())).withComponent("badges", badges), player));
            for (SettingMessage error : session.errors.getOrDefault(setting, List.of())) {
                body.add(MessageUtils.component(Message.SETTINGS_EDITOR_TOOLTIP_ERROR, new Placeholders().withComponent("problem", this.problem(error, player)), player));
            }
        }
        List<SettingsPage.Button> buttons = new ArrayList<>();
        if (!changes.isEmpty()) {
            buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_APPLY, new Placeholders(), player), MessageUtils.component(Message.SETTINGS_EDITOR_APPLY_TOOLTIP, new Placeholders(), player),
                    (clicker, values) -> this.apply(clicker, session)));
            buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_DISCARD, new Placeholders(), player), MessageUtils.component(Message.SETTINGS_EDITOR_DISCARD_TOOLTIP, new Placeholders(), player),
                    (clicker, values) -> {
                        session.restart();
                        this.showHome(clicker, session);
                    }));
        }
        SettingsPage.Button back = new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_BACK, new Placeholders(), player), null, (clicker, values) -> this.showHome(clicker, session));
        Component title = MessageUtils.component(Message.SETTINGS_EDITOR_REVIEW_TITLE, new Placeholders().withComponent("title", this.title(session)), player);
        this.view.show(player, new SettingsPage(title, body, List.of(), buttons, back, 2));
    }

    private void apply(Player player, SettingsSession session) {
        SettingsTransaction transaction = session.transaction;
        transaction.commit(player).whenComplete((result, error) -> this.playerThread.accept(player, () -> {
            if (error != null) {
                this.showResult(player, session, new SettingsCommitResult(SettingsCommitStatus.FAILED, transaction.changes(), Map.of(),
                        SettingMessages.message(SettingMessages.COMMIT_FAILED, "reason", String.valueOf(error.getMessage()))));
            } else {
                this.showResult(player, session, result);
            }
        }));
    }

    private void showResult(Player player, SettingsSession session, SettingsCommitResult result) {
        List<Component> body = new ArrayList<>();
        List<SettingsPage.Button> buttons = new ArrayList<>();
        SettingsPage.Button back = new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_BACK, new Placeholders(), player), null, (clicker, values) -> this.showHome(clicker, session));
        Component message = result.message() == null ? Component.empty()
                : MessageUtils.component(Message.SETTINGS_EDITOR_ERROR, new Placeholders().withComponent("message", this.problem(result.message(), player)), player);
        switch (result.status()) {
            case APPLIED -> {
                body.add(MessageUtils.component(Message.SETTINGS_EDITOR_SAVED, new Placeholders().withNumber("count", result.changes().size()), player));
                boolean needsReload = false;
                for (SettingChange<?> change : result.pendingEffect()) {
                    boolean restart = change.setting().applyMode() == ApplyMode.RESTART;
                    needsReload |= !restart;
                    body.add(MessageUtils.component(restart ? Message.SETTINGS_EDITOR_AFTER_RESTART : Message.SETTINGS_EDITOR_AFTER_RELOAD, new Placeholders().withFormatted("label", this.label(session, change.setting())), player));
                }
                session.restart();
                if (needsReload && player.hasPermission(this.reloadPermission)) {
                    buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_RELOAD_NOW, new Placeholders(), player), null, (clicker, values) -> this.reload.accept(clicker)));
                }
                buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_BACK_TO_SETTINGS, new Placeholders(), player), null, (clicker, values) -> this.showHome(clicker, session)));
                back = new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_CLOSE, new Placeholders(), player), null, (clicker, values) -> this.forget(clicker.getUniqueId()));
            }
            case NO_CHANGES -> {
                this.showHome(player, session);
                return;
            }
            case INVALID, DENIED -> {
                session.errors.putAll(result.problems());
                body.add(message);
                buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_BACK_TO_REVIEW, new Placeholders(), player), null, (clicker, values) -> this.showReview(clicker, session)));
            }
            case CONFLICT -> {
                body.add(message);
                body.add(MessageUtils.component(Message.SETTINGS_EDITOR_CONFLICT_KEPT, new Placeholders(), player));
                buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_READ_AND_REVIEW, new Placeholders(), player), null, (clicker, values) -> {
                    session.settings.reload();
                    this.rebase(session);
                    this.showReview(clicker, session);
                }));
            }
            case CANCELLED, FAILED -> {
                body.add(message);
                buttons.add(new SettingsPage.Button(MessageUtils.component(Message.SETTINGS_EDITOR_BACK_TO_REVIEW, new Placeholders(), player), null, (clicker, values) -> this.showReview(clicker, session)));
            }
        }
        this.view.show(player, new SettingsPage(this.title(session), body, List.of(), buttons, back, 1));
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
