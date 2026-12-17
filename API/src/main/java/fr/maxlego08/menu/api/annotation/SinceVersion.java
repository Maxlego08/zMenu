package fr.maxlego08.menu.api.annotation;

import org.jetbrains.annotations.NotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Skips an {@code @Auto*} class when the server runs a Minecraft version older than {@link #value()}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface SinceVersion {
    /**
     * The oldest Minecraft version the class is registered on, such as {@code 1.21.4}.
     *
     * @return the minimum version, inclusive
     */
    @NotNull
    String value();
}
