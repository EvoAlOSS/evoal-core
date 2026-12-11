package de.evoal.core.api.validation.constraints;

import java.util.Optional;

/**
 * The role of a {@link ConstraintCheckerComponent} that checks a constraint annotation on
 *   values that exist only during a run, e.g. the rows of the pipeline step
 *   {@code 'constraint-validation'}. {@link ConstraintCheckers#forRuntime} creates it at the
 *   start of the component that checks the values, so an annotation that cannot be checked at
 *   run time stops that component at its start, not at the first value.
 */
public interface RuntimeChecker extends ConstraintCheckerComponent {
    /**
     * Checks a value of the run against the constraint.
     *
     * @param value For an annotation on an attribute or on data, the value of the run: a number,
     *   boolean, string or enum literal, a list for an array, or an {@code EObject} for an
     *   instance. For an annotation on a type, the {@code EObject} of that type.
     * @return The result of the check: satisfied or violated, never
     *   {@link ConstraintCheck.NotCheckable}.
     * @throws IllegalArgumentException if the value cannot be checked against the constraint,
     *   e.g. a string against a boundary.
     */
    public ConstraintCheck checkRuntimeValue(final Object value);

    /**
     * Tells why the configured annotation cannot be checked on the values of a run, e.g. a
     *   condition that selects objects of the configuration tree. {@link ConstraintCheckers}
     *   asks it after the configuration of the checker.
     *
     * @return Why the annotation cannot be checked at run time, empty if it can.
     */
    public default Optional<String> runtimeProblem() {
        return Optional.empty();
    }
}
