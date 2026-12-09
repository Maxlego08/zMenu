package fr.maxlego08.menu.api.resolvable.paper;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import fr.robie.minimessageflow.Template;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

/**
 * A text component, written in the configured text format, that may hold placeholders rendered for each build.
 */
public final class ResolvableComponent extends ParsableResolvable<Component> {
    private final MetaUpdater paperMetaUpdater;
    /**
     * The expression compiled once, or null for a fixed component.
     */
    private final transient @Nullable Template template;

    private ResolvableComponent(@Nullable Component resolvedValue, @Nullable String expression, @NotNull MetaUpdater paperMetaUpdater) {
        super(resolvedValue, expression);
        this.paperMetaUpdater = paperMetaUpdater;
        this.template = expression == null ? null : TextService.get().flow().compile(expression);
    }

    /**
     * Creates a resolvable holding a fixed component.
     *
     * @param value            the component
     * @param paperMetaUpdater converts text to components
     * @return the resolvable
     */
    @NotNull
    public static ResolvableComponent ofValue(@NotNull Component value, @NotNull MetaUpdater paperMetaUpdater) {
        return new ResolvableComponent(value, null, paperMetaUpdater);
    }

    /**
     * Creates a resolvable holding a text expression, compiled now and rendered at each build.
     *
     * @param expression       the text
     * @param paperMetaUpdater converts text to components
     * @return the resolvable
     */
    @NotNull
    public static ResolvableComponent ofExpression(@NotNull String expression, @NotNull MetaUpdater paperMetaUpdater) {
        return new ResolvableComponent(null, expression, paperMetaUpdater);
    }

    /**
     * Reads a configured text: an expression when it contains placeholders, a fixed component otherwise.
     *
     * @param value            the text
     * @param paperMetaUpdater converts text to components
     * @return the resolvable
     */
    @NotNull
    public static ResolvableComponent auto(@NotNull String value, @NotNull MetaUpdater paperMetaUpdater) {
        return auto(value, paperMetaUpdater::getComponent, (component, string) -> new ResolvableComponent(component, string, paperMetaUpdater));
    }

    /**
     * Like {@link #auto}, but returns null for a null text.
     *
     * @param value            the text, may be null
     * @param paperMetaUpdater converts text to components
     * @return the resolvable, or null
     */
    @Nullable
    public static ResolvableComponent autoOrNull(@Nullable String value, @NotNull MetaUpdater paperMetaUpdater) {
        return autoOrNull(value, paperMetaUpdater::getComponent, (component, string) -> new ResolvableComponent(component, string, paperMetaUpdater));
    }

    /**
     * The fixed component, or the expression, compiled when this was made, rendered with the build's values and
     * PlaceholderAPI for its player.
     */
    @Override
    public @Nullable Component resolve(@NotNull BuildContext context) {
        Template template = this.template;
        if (template == null) {
            return this.getResolvedValue();
        }
        return template.render(context.getPlaceholders().values(), context.getPlayer());
    }

    /**
     * Static when it holds a component, or text without placeholders or value tags.
     */
    @Override
    public boolean isStatic() {
        return this.template == null || this.template.isStatic();
    }

    @Override
    protected @Nullable Component parse(@NotNull String value) {
        return this.paperMetaUpdater.getComponent(value);
    }

    @Override
    protected @NotNull Object serializeValue(@NotNull Component value) {
        return this.paperMetaUpdater.getMiniMessage(value);
    }
}
