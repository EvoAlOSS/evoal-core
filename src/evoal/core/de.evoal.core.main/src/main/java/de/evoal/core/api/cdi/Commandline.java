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

    /**
     * @return Whether the parameter can be given several times: its value is then the list of the values in the order
     *   of the command line. Every other parameter keeps the value of its last argument.
     */
    @Nonbinding boolean repeatable() default false;
}
