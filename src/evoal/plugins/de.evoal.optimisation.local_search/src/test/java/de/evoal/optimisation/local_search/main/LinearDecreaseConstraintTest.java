package de.evoal.optimisation.local_search.main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.languages.base.ElementSwitch;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.ol.OptimisationModule;

/**
 * The constraint of {@code 'linear-decrease'} (#255): its 10 {@code 'iterations'} must not exceed
 *   the {@code 'maximum-iterations'} of an {@code 'iteration-count'} that bounds the run, on the
 *   configurations of {@code de/evoal/optimisation/local_search/test/linear}.
 */
public class LinearDecreaseConstraintTest {
    private static void assertSatisfied(final String configuration) {
        // when
        final ConstraintCheck result = check(configuration);

        // then
        Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, result);
    }

    private static void assertViolated(final String configuration) {
        // when
        final ConstraintCheck result = check(configuration);

        // then
        Assertions.assertInstanceOf(ConstraintCheck.Violated.class, result);
    }

    private static ConstraintCheck check(final String configuration) {
        final String file = "de/evoal/optimisation/local_search/test/linear/" + configuration + ".ol";
        final OptimisationModule module = LanguageHelper.loadFromClasspath(file);
        final Instance algorithm = module.getAlgorithm();
        final Instance accepting = instanceIn(algorithm, "accepting-strategy");
        final Instance decrease = instanceIn(accepting, "decreasing-function");
        final ClassDefinition type = decrease.getDefinition();
        final Expression annotation = type.getConstraints().getFirst();
        final Instance constraint = elementOf(annotation);
        final Expression expression = constraint.findAttribute("expression").getValue();
        final MultiVariateChecker checker = new MultiVariateChecker(expression);

        return checker.check(decrease);
    }

    private static Instance elementOf(final Expression expression) {
        return (Instance) ElementSwitch.elementOf(expression).orElseThrow();
    }

    private static Instance instanceIn(final Instance instance, final String attribute) {
        final Expression value = instance.findAttribute(attribute).getValue();

        return elementOf(value);
    }

    @Nested
    @DisplayName("given an iteration count that bounds the run")
    class BoundedRun {
        @Test
        public void asManyIterationsAreAccepted() {
            assertSatisfied("equal");
        }

        @Test
        public void moreIterationsAreRejected() {
            assertViolated("top-level");
        }

        @Test
        public void moreIterationsAreRejectedInNestedAnyOfs() {
            assertViolated("nested-any-of");
        }
    }

    @Nested
    @DisplayName("given no iteration count that bounds the run")
    class UnboundedRun {
        @Test
        public void anyNumberOfIterationsIsAccepted() {
            assertSatisfied("none");
        }

        @Test
        public void anyNumberOfIterationsIsAcceptedWithAnIterationCountInAnAllOf() {
            assertSatisfied("all-of");
        }
    }
}
