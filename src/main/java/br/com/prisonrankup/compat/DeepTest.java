package br.com.prisonrankup.compat;

import java.lang.annotation.*;

/** Metadata consumed by DeepGameTestRegistry when registering real NeoForge tests. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface DeepTest {
    String template();
    int timeoutTicks() default 100;
    String batch() default "deep_prison";
}
