package fr.maxlego08.menu.api.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@link fr.maxlego08.menu.api.requirement.PermissibleLoader} that is registered automatically at startup, or
 * through {@code MenuPlugin#registerAutoClasses} for an addon.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface AutoPermissibleLoader {
}
