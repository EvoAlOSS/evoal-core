package de.evoal.optimisation.ea.main.comparator;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.ea.Candidates;

/**
 * The value of {@code 'crowded-comparator'}: Pareto dominance on the canonical fitness.
 */
class ParetoValueTest {
    private static OptimisationValue value(final double f1, final double f2) {
        return Candidates.withTwoComponents(f1, f2).value();
    }

    @Nested
    @DisplayName("given values of two fitness components without violations")
    class TwoComponents {
        @Test
        @DisplayName("a dominating value is better, a dominated one worse")
        void dominance() {
            // given
            final OptimisationValue dominating = value(1, 2);
            final OptimisationValue dominated = value(2, 2);

            // when
            final boolean better = dominating.isBetter(dominated);
            final boolean worse = dominated.isWorse(dominating);

            // then
            Assertions.assertTrue(better);
            Assertions.assertTrue(worse);
        }

        @Test
        @DisplayName("incomparable and equal values compare as equal")
        void incomparable() {
            // given
            final OptimisationValue reference = value(1, 3);
            final OptimisationValue incomparable = value(3, 1);
            final OptimisationValue same = value(1, 3);

            // when
            final boolean incomparableIsEqual = reference.isEqual(incomparable);
            final boolean sameIsEqual = reference.isEqual(same);

            // then
            Assertions.assertTrue(incomparableIsEqual);
            Assertions.assertTrue(sameIsEqual);
        }

        @Test
        @DisplayName("the distance is the sum of the absolute differences")
        void distance() {
            // given
            final ParetoValue reference = (ParetoValue) value(1, 3);
            final OptimisationValue other = value(2, 1);

            // when
            final double distance = reference.distanceFrom(other);

            // then
            Assertions.assertEquals(3.0, distance, 1e-12);
        }
    }

    @Nested
    @DisplayName("given values with violations")
    class Violations {
        @Test
        @DisplayName("a feasible value is better than a dominating infeasible one")
        void constrainedDominance() {
            // given
            final Fitness dominated = Candidates.withTwoComponents(5, 5).fitness();
            final Fitness dominating = Candidates.withTwoComponents(1, 1).fitness();
            final OptimisationValue feasible = new ParetoValue(null, dominated, List.of(), 0.0);
            final OptimisationValue infeasible = new ParetoValue(null, dominating, List.of(), 0.5);

            // when
            final boolean feasibleIsBetter = feasible.isBetter(infeasible);
            final boolean infeasibleIsWorse = infeasible.isWorse(feasible);

            // then
            Assertions.assertTrue(feasibleIsBetter);
            Assertions.assertTrue(infeasibleIsWorse);
        }
    }
}
