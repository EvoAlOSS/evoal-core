package de.evoal.core.main.validation.constraints;

import java.util.Collection;
import java.util.Optional;

import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.RuntimeChecker;

/**
 * Base class of the checkers of {@code @LowerBoundary} and {@code @UpperBoundary}: a number
 *   is compared with the {@code boundary}, which is included if {@code inclusive} is set. For
 *   an array, every element is checked (also of nested arrays). The checker checks the
 *   configuration and the numbers of a run.
 */
abstract class BoundaryChecker implements ConfigurationChecker, RuntimeChecker {
    /**
     * The boundary as written in the annotation, e.g. {@code 0} or {@code 1.0}.
     */
    private Number boundary;

    @Inject
    private AttributeHelper helper;

    /**
     * Whether the boundary itself is allowed.
     */
    private boolean inclusive;

    BoundaryChecker() {
    }

    /**
     * Creates a configured checker, e.g., for tests.
     */
    BoundaryChecker(final Number boundary, final boolean inclusive) {
        this.boundary = boundary;
        this.inclusive = inclusive;
    }

    @Override
    public ConstraintCheck check(final Object value) {
        return check(value, "").orElseGet(() -> ConstraintCheck.notCheckable("its value is only known during the "
                                                                              + "run"));
    }

    /**
     * @param value A number or a list of numbers and lists.
     * @param element The position of the value in the checked array, e.g. {@code [1][0]}, empty for
     *   the value itself.
     * @return The result of the check, empty if the value or one of its elements is no number.
     */
    private Optional<ConstraintCheck> check(final Object value, final String element) {
        if(value instanceof Collection<?> elements) {
            int index = 0;
            for(final Object child : elements) {
                final Optional<ConstraintCheck> result = check(child, element + "[" + index++ + "]");
                final boolean isSatisfied = result.isPresent() && result.get() instanceof ConstraintCheck.Satisfied;
                if(!isSatisfied) {
                    return result;
                }
            }

            return Optional.of(ConstraintCheck.satisfied());
        }

        if(!(value instanceof Number number)) {
            return Optional.empty();
        }

        final double actual = number.doubleValue();
        final double bound = boundary.doubleValue();
        if(Double.isNaN(actual) || violates(actual, bound, inclusive)) {
            final String subject = element.isEmpty() ? "is " : "has the element " + element + " = ";
            final String comparison = operator(inclusive);

            final String message = subject + number + ", but must be " + comparison + " " + boundary;

            return Optional.of(ConstraintCheck.violated(message));
        }

        return Optional.of(ConstraintCheck.satisfied());
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the value or one of its elements is no number.
     */
    @Override
    public ConstraintCheck checkRuntimeValue(final Object value) {
        return check(value, "").orElseThrow(() -> new IllegalArgumentException("A boundary checks numbers, but the "
                                                                                + "value is " + value + "."));
    }

    @Override
    public ConstraintCheckerComponent init(final EObject config) throws InitializationException {
        final Object value = helper.lookup(config, "boundary");
        if(!(value instanceof Number number)) {
            throw new InitializationException("The boundary of a boundary annotation has to be a number, but is '"
                                              + value + "'.");
        }

        boundary = number;
        inclusive = helper.<Boolean>lookup(config, "inclusive");

        return this;
    }

    /**
     * @return The comparison a valid value satisfies, e.g. {@code >=}.
     */
    protected abstract String operator(final boolean inclusive);

    /**
     * @return {@code true} if the value lies on the wrong side of the boundary.
     */
    protected abstract boolean violates(final double value, final double boundary, final boolean inclusive);
}
