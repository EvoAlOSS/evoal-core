package de.evoal.optimisation.main.stopping;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The improvement test of the stagnation criterion ({@link Stagnation}) with absolute and relative tolerances.
 */
public class StagnationTest {
    @Nested
    @DisplayName("given no tolerance")
    class NoTolerance {
        private final Stagnation stagnation = new Stagnation(0.0, 0.0);

        @Test
        public void nonFiniteValuesNeverImprove() {
            // when
            final boolean nanImproves = stagnation.update(Double.NaN);
            final boolean negativeInfinityImproves = stagnation.update(Double.NEGATIVE_INFINITY);
            final double referenceWithoutFiniteValue = stagnation.reference();
            final boolean finiteImproves = stagnation.update(3.0);
            final boolean laterNanImproves = stagnation.update(Double.NaN);
            final double reference = stagnation.reference();

            // then
            final boolean withoutReference = Double.isNaN(referenceWithoutFiniteValue);

            Assertions.assertFalse(nanImproves);
            Assertions.assertFalse(negativeInfinityImproves);
            Assertions.assertTrue(withoutReference);
            Assertions.assertTrue(finiteImproves);
            Assertions.assertFalse(laterNanImproves);
            Assertions.assertEquals(3.0, reference);
        }

        @Test
        public void resetForgetsReferenceAndCount() {
            // given
            stagnation.update(1.0);
            stagnation.update(2.0);

            // when
            stagnation.reset();

            // then
            final double reference = stagnation.reference();
            final int iterationsWithoutImprovement = stagnation.iterationsWithoutImprovement();
            final boolean improves = stagnation.update(7.0);
            final boolean withoutReference = Double.isNaN(reference);

            Assertions.assertTrue(withoutReference);
            Assertions.assertEquals(0, iterationsWithoutImprovement);
            Assertions.assertTrue(improves);
        }

        @Test
        public void theFirstFiniteValueSetsTheReference() {
            // when
            final boolean improvement = stagnation.update(5.0);

            // then
            final double reference = stagnation.reference();
            final int iterationsWithoutImprovement = stagnation.iterationsWithoutImprovement();

            Assertions.assertTrue(improvement);
            Assertions.assertEquals(5.0, reference);
            Assertions.assertEquals(0, iterationsWithoutImprovement);
        }

        @Test
        public void withoutToleranceEveryDecreaseImprovesAndEqualValuesDoNot() {
            // given
            stagnation.update(5.0);

            // when
            final boolean decreaseImproves = stagnation.update(4.999);
            final boolean equalValueImproves = stagnation.update(4.999);
            final boolean increaseImproves = stagnation.update(6.0);

            // then
            final int iterationsWithoutImprovement = stagnation.iterationsWithoutImprovement();

            Assertions.assertTrue(decreaseImproves);
            Assertions.assertFalse(equalValueImproves);
            Assertions.assertFalse(increaseImproves);
            Assertions.assertEquals(2, iterationsWithoutImprovement);
        }
    }

    @Nested
    @DisplayName("given an absolute tolerance of 0.1")
    class AbsoluteTolerance {
        private final Stagnation stagnation = new Stagnation(0.1, 0.0);

        @Test
        public void anImprovementBeyondTheToleranceResetsTheCount() {
            // given
            stagnation.update(1.0);
            stagnation.update(0.95);

            // when
            final boolean improvement = stagnation.update(0.85);

            // then
            final double reference = stagnation.reference();
            final int iterationsWithoutImprovement = stagnation.iterationsWithoutImprovement();

            Assertions.assertTrue(improvement);
            Assertions.assertEquals(0.85, reference);
            Assertions.assertEquals(0, iterationsWithoutImprovement);
        }

        @Test
        public void anImprovementWithinTheToleranceDoesNotCount() {
            // given
            stagnation.update(1.0);

            // when
            final boolean improvement = stagnation.update(0.95);

            // then
            final double reference = stagnation.reference();
            final int iterationsWithoutImprovement = stagnation.iterationsWithoutImprovement();

            Assertions.assertFalse(improvement);
            Assertions.assertEquals(1.0, reference);
            Assertions.assertEquals(1, iterationsWithoutImprovement);
        }

        @Test
        public void smallImprovementsAddUpAgainstTheReference() {
            // given
            stagnation.update(1.0);

            // when: 0.04 per iteration, the third step is 0.12 below the reference
            final boolean firstImproves = stagnation.update(0.96);
            final boolean secondImproves = stagnation.update(0.92);
            final boolean thirdImproves = stagnation.update(0.88);

            // then
            final int iterationsWithoutImprovement = stagnation.iterationsWithoutImprovement();

            Assertions.assertFalse(firstImproves);
            Assertions.assertFalse(secondImproves);
            Assertions.assertTrue(thirdImproves);
            Assertions.assertEquals(0, iterationsWithoutImprovement);
        }
    }

    @Nested
    @DisplayName("given a relative tolerance of 10 %")
    class RelativeTolerance {
        private final Stagnation stagnation = new Stagnation(0.0, 0.1);

        @Test
        public void aNegativeReferenceUsesItsMagnitude() {
            // given
            stagnation.update(-100.0);

            // when: the tolerance is 10, an improvement is below -110
            final double tolerance = stagnation.tolerance();
            final boolean withinToleranceImproves = stagnation.update(-109.0);
            final boolean beyondToleranceImproves = stagnation.update(-111.0);

            // then
            Assertions.assertEquals(10.0, tolerance, 1e-12);
            Assertions.assertFalse(withinToleranceImproves);
            Assertions.assertTrue(beyondToleranceImproves);
        }

        @Test
        public void theToleranceScalesWithTheReference() {
            // given
            stagnation.update(100.0);

            // when: the tolerance is 10
            final boolean withinToleranceImproves = stagnation.update(91.0);
            final boolean beyondToleranceImproves = stagnation.update(89.0);

            // then
            final double tolerance = stagnation.tolerance();

            Assertions.assertFalse(withinToleranceImproves);
            Assertions.assertTrue(beyondToleranceImproves);
            Assertions.assertEquals(8.9, tolerance, 1e-12);
        }
    }

    @Nested
    @DisplayName("given an absolute tolerance of 0.5 and a relative tolerance of 10 %")
    class BothTolerances {
        private final Stagnation stagnation = new Stagnation(0.5, 0.1);

        @Test
        public void theLargerToleranceCounts() {
            // given: absolute 0.5, relative 10 % of 2 = 0.2
            stagnation.update(2.0);

            // when
            final double tolerance = stagnation.tolerance();
            final boolean withinToleranceImproves = stagnation.update(1.6);
            final boolean beyondToleranceImproves = stagnation.update(1.4);

            // then
            Assertions.assertEquals(0.5, tolerance, 1e-12);
            Assertions.assertFalse(withinToleranceImproves);
            Assertions.assertTrue(beyondToleranceImproves);
        }
    }

    @Nested
    @DisplayName("given negative or non-finite tolerances")
    class InvalidTolerances {
        @Test
        public void negativeOrNonFiniteTolerancesAreRejected() {
            // when
            final Executable negativeAbsolute = () -> new Stagnation(-0.1, 0.0);
            final Executable negativeRelative = () -> new Stagnation(0.0, -0.1);
            final Executable undefinedAbsolute = () -> new Stagnation(Double.NaN, 0.0);
            final Executable infiniteRelative = () -> new Stagnation(0.0, Double.POSITIVE_INFINITY);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, negativeAbsolute);
            Assertions.assertThrows(IllegalArgumentException.class, negativeRelative);
            Assertions.assertThrows(IllegalArgumentException.class, undefinedAbsolute);
            Assertions.assertThrows(IllegalArgumentException.class, infiniteRelative);
        }
    }
}
