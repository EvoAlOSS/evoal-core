package de.evoal.core.api.validation.constraints;

import lombok.NonNull;

/**
 * The configured checker of a constraint annotation in one of its roles together with the
 *   annotation's {@code severity}, which is common to all annotations and therefore not read by
 *   the checker itself.
 *
 * @param checker The configured checker, a {@link ConfigurationChecker} or a
 *   {@link RuntimeChecker}.
 * @param severity How serious a violation is.
 * @param <C> The role of the checker.
 */
public record ConfiguredChecker<C extends ConstraintCheckerComponent>(@NonNull C checker, @NonNull Severity severity) {
}
