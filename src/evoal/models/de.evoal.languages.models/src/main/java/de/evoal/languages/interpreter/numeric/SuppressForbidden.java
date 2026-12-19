package de.evoal.languages.interpreter.numeric;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Allows a method of {@link ArithmeticNumberOperations} to call a function that the build forbids
 *   (forbiddenapis recognises the annotation by its full name, see the POM of the aggregation). The models
 *   cannot use {@code EvoalMath} of core.main, which depends on them. The annotation is package-private, so
 *   only this package can use it.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
@interface SuppressForbidden {
}
