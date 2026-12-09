package fr.maxlego08.menu.api.annotation;

import fr.maxlego08.menu.api.configuration.Configuration;
import org.jetbrains.annotations.NotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Skips an {@code @Auto*} class when the server lacks a feature it needs.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RequireSupport {
    /**
     * The feature the class needs.
     *
     * @return the required support
     */
    @NotNull SupportType value() default SupportType.DIALOG;

    /**
     * A feature the server may or may not support.
     */
    enum SupportType {
        /**
         * Paper dialogs.
         */
        DIALOG {
            @Override
            public boolean evaluate() {
                return Configuration.HAS_DIALOG_SUPPORT;
            }
        },
        /**
         * Bedrock forms.
         */
        BEDROCK_INVENTORY {
            @Override
            public boolean evaluate() {
                return Configuration.HAS_BEDROCK_INVENTORY_SUPPORT;
            }
        };

        /**
         * Tells whether the server supports this feature.
         *
         * @return true when supported
         */
        public abstract boolean evaluate();
    }
}
