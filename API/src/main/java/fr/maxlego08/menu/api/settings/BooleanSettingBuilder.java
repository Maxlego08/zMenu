package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Builds a boolean {@link Setting}. Created by {@link Setting#bool(String)}.
 */
public final class BooleanSettingBuilder extends SettingBuilder<Boolean, BooleanSettingBuilder> {

    BooleanSettingBuilder(@NotNull String id) {
        super(id, SettingTypes.BOOLEAN);
    }

    @Override
    protected @NotNull BooleanSettingBuilder self() {
        return this;
    }

    /**
     * Sets the texts editors show for each value.
     *
     * @param trueLabel  the MiniMessage text shown for {@code true} ({@link SettingAttribute#TRUE_LABEL})
     * @param falseLabel the MiniMessage text shown for {@code false} ({@link SettingAttribute#FALSE_LABEL})
     * @return this builder
     */
    @Contract("_, _ -> this")
    @NotNull
    public BooleanSettingBuilder labels(@NotNull String trueLabel, @NotNull String falseLabel) {
        return this.attribute(SettingAttribute.TRUE_LABEL, trueLabel).attribute(SettingAttribute.FALSE_LABEL, falseLabel);
    }
}
