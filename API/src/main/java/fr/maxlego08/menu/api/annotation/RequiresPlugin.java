package fr.maxlego08.menu.api.annotation;

import org.jetbrains.annotations.NotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Skips an {@code @Auto*} class when a plugin is missing, disabled or of the wrong version.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RequiresPlugin {
    /**
     * The name of the required plugin.
     *
     * @return the plugin name
     */
    @NotNull
    String value();

    /**
     * The version the installed plugin's version is compared with through {@link #type()}; empty to accept any version.
     *
     * @return the required version, or empty
     */
    @NotNull
    String version() default "";

    /**
     * How the installed version must compare with {@link #version()}.
     *
     * @return the comparison
     */
    @NotNull
    Comparison type() default Comparison.GREATER_THAN_OR_EQUAL_TO;

    /**
     * Whether the plugin only has to be installed or also enabled.
     *
     * @return the check mode
     */
    @NotNull
    CheckMode checkMode() default CheckMode.EXISTS;

    /**
     * What is checked about the required plugin.
     */
    enum CheckMode {
        /**
         * The plugin is installed.
         */
        EXISTS,
        /**
         * The plugin is installed and enabled.
         */
        EXISTS_AND_ENABLED
    }

    /**
     * How the installed version must compare with the required one.
     */
    enum Comparison {
        /**
         * The installed version is newer.
         */
        GREATER_THAN,
        /**
         * The installed version is the same or newer.
         */
        GREATER_THAN_OR_EQUAL_TO,
        /**
         * The installed version is older.
         */
        LESS_THAN,
        /**
         * The installed version is the same or older.
         */
        LESS_THAN_OR_EQUAL_TO,
        /**
         * The installed version is the same.
         */
        EQUAL,
        /**
         * The installed version is different.
         */
        NOT_EQUAL;

        /**
         * Tells whether a comparison result satisfies this comparison.
         *
         * @param result the result of comparing the installed version with the required one, as {@link Comparable#compareTo}
         * @return true when the installed version is accepted
         */
        public boolean compare(int result) {
            return switch (this) {
                case GREATER_THAN -> result > 0;
                case GREATER_THAN_OR_EQUAL_TO -> result >= 0;
                case LESS_THAN -> result < 0;
                case LESS_THAN_OR_EQUAL_TO -> result <= 0;
                case EQUAL -> result == 0;
                case NOT_EQUAL -> result != 0;
            };
        }
    }

}
