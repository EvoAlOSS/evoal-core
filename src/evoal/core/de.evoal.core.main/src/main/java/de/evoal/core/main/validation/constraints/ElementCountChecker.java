package de.evoal.core.main.validation.constraints;

import java.util.Collection;

import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.RuntimeChecker;

/**
 * Base class of the checkers of {@code @MinimumNumberOfElements} and
 *   {@code @MaximumNumberOfElements}: the number of elements of an array is compared with
 *   the {@code bound}. The checker checks the configuration and the arrays of a run.
 */
abstract class ElementCountChecker implements ConfigurationChecker, RuntimeChecker {
    /**
     * The number of elements the array needs at least or may have at most.
     */
    private int bound;

    @Inject
    private AttributeHelper helper;

    ElementCountChecker() {
    }

    /**
     * Creates a configured checker, e.g., for tests.
     */
    ElementCountChecker(final int bound) {
        this.bound = bound;
    }

    @Override
    public ConstraintCheck check(final Object value) {
        if(!(value instanceof Collection<?> elements)) {
            return ConstraintCheck.notCheckable("its elements are only known during the run");
        }

        return check(elements);
    }

    private ConstraintCheck check(final Collection<?> elements) {
        final int size = elements.size();
        if(violates(size, bound)) {
            final String counted = size == 1 ? " element" : " elements";
            final String requirement = requirement(bound);

            return ConstraintCheck.violated("has " + size + counted + ", but " + requirement);
        }

        return ConstraintCheck.satisfied();
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the value is no array.
     */
    @Override
    public ConstraintCheck checkRuntimeValue(final Object value) {
        if(!(value instanceof Collection<?> elements)) {
            throw new IllegalArgumentException("A number of elements is checked on arrays, but the value is " + value
                                               + ".");
        }

        return check(elements);
    }

    @Override
    public ConstraintCheckerComponent init(final EObject config) throws InitializationException {
        bound = helper.<Integer>lookup(config, "bound");

        return this;
    }

    /**
     * @return The requirement for the message, e.g. "needs at least 1".
     */
    protected abstract String requirement(final int bound);

    /**
     * @return {@code true} if the number of elements violates the bound.
     */
    protected abstract boolean violates(final int size, final int bound);
}
