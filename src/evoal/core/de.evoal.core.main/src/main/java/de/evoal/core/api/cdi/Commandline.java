package de.evoal.core.api.cdi;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.enterprise.util.Nonbinding;
import jakarta.inject.Qualifier;

/**
 * Annotation for documenting main classes.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Qualifier
@Target({ElementType.FIELD})
public @interface Commandline {
    /**
     * @return The application that accept this parameter.
     */
    @Nonbinding String [] main();

    /**
     * @return Parameter name.
     */
    @Nonbinding String name();

    /**
     * @return The documentation.
     */
    @Nonbinding String doc();
}
