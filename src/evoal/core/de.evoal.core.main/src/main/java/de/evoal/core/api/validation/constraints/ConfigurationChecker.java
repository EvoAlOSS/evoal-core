package de.evoal.core.api.validation.constraints;

/**
 * The role of a {@link ConstraintCheckerComponent} that checks a constraint annotation on the
 *   parsed configuration when it is loaded, before the run starts. The
 *   {@link de.evoal.core.main.validation.ConstraintValidator} calls it.
 *
 * <p>This role is meant to move to the Langium validator of the EvoAl IDE extensions once its
 *   language server replaces the Xtext parser. A checker that also has the
 *   {@link RuntimeChecker} role then keeps only that one.</p>
 */
public interface ConfigurationChecker extends ConstraintCheckerComponent {
    /**
     * Checks a value of the configuration against the constraint.
     *
     * @param value For an annotation on an attribute, the value of the attribute as the
     *   languages' interpreter computes it from the configuration: a number, boolean or
     *   string, a list for an array, the parsed {@code Instance} for an instance, or the
     *   referenced definition for values that are only known during the run (e.g. data).
     *   For an annotation on a type, the parsed {@code Instance} of that type.
     * @return The result of the check, {@link ConstraintCheck.NotCheckable} for a value that is
     *   only known during the run.
     */
    public ConstraintCheck check(final Object value);
}
