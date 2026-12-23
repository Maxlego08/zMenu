package fr.maxlego08.menu.requirement.permissible;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.requirement.PlaceholderAction;
import fr.maxlego08.menu.api.requirement.type.DataPermissible;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.players.DataManager;
import fr.robie.minimessageflow.TextTemplate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The {@code data} requirement. A missing or expired value is compared as its default of {@code default_values.yml},
 * like the {@code value} placeholders do. Values not read from the database yet never pass, negated or not.
 */
public class ZDataPermissible extends DataPermissible {

    private final TextTemplate key;
    private final PlaceholderAction action;
    private final TextTemplate value;
    private final VariableScope scope;
    private final TextTemplate target;
    private final boolean negated;

    public ZDataPermissible(@Nullable String key, @Nullable PlaceholderAction action, @Nullable String value, @NotNull VariableScope scope, @Nullable String target,
                            boolean negated, @NotNull List<Action> denyActions, @NotNull List<Action> successActions) {
        super(denyActions, successActions);
        this.key = TextService.text(key);
        this.action = action;
        this.value = TextService.text(value);
        this.scope = scope;
        this.target = TextService.text(target);
        this.negated = negated;
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        DataManager dataManager = ((ZMenuPlugin) context.plugin()).getDataManager();
        VariableRef ref = context.plugin().getVariableService().ref(this.scope, this.findOwner(context), TextService.render(this.key, context.placeholders(), context.player()));
        if (!dataManager.isInMemory(ref)) return false;
        return this.negated != this.matches(context, dataManager, ref);
    }

    private boolean matches(MenuContext context, DataManager dataManager, VariableRef ref) {
        if (this.value == null) return context.plugin().getVariableService().getCached(ref).isPresent();
        Optional<String> stored = dataManager.findValue(ref);
        if (stored.isEmpty()) return false;
        String expected = TextService.render(this.value, context.placeholders(), context.player());
        return ZPlaceholderPermissible.compare(this.action, asStored(ref, stored.get()), asStored(ref, expected), false);
    }

    /**
     * A value as it is once stored: {@code 5.0} is the number {@code 5}.
     */
    private static String asStored(VariableRef ref, String value) {
        return Variable.of(ref, value, 0).text();
    }

    private UUID findOwner(MenuContext context) {
        if (this.target == null || this.scope != VariableScope.PLAYER) return context.player().getUniqueId();
        String name = TextService.render(this.target, context.placeholders(), context.player());
        try {
            return UUID.fromString(name);
        } catch (IllegalArgumentException exception) {
            return OfflinePlayerCache.get(name).getUniqueId();
        }
    }

    @Override
    protected void serializeProperties(@NotNull Map<String, Object> map) {
        map.put("type", "data");
        map.put("key", this.getKey());
        if (this.value != null) {
            if (this.action != PlaceholderAction.EQUALS_STRING) map.put("action", this.action.name());
            map.put("value", this.getValue());
        }
        if (this.scope != VariableScope.PLAYER) map.put("scope", this.scope.id());
        if (this.target != null) map.put("target", TextService.source(this.target));
        if (this.negated) map.put("negate", true);
    }

    @Override
    public boolean isValid() {
        return this.key != null && (this.value == null || this.action != null);
    }

    @Override
    public @Nullable String getKey() {
        return TextService.source(this.key);
    }

    @Override
    public @Nullable PlaceholderAction getAction() {
        return this.action;
    }

    @Override
    public @Nullable String getValue() {
        return TextService.source(this.value);
    }

    @Override
    public @NotNull VariableScope getScope() {
        return this.scope;
    }

    @Override
    public boolean isNegated() {
        return this.negated;
    }
}
