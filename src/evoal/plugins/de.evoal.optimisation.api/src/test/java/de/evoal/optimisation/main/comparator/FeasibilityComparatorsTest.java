package de.evoal.optimisation.main.comparator;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.TestConstraints;
import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;

/**
 * The feasibility rules ({@link FeasibilityComparator}) and the epsilon-level comparison
 *   ({@link EpsilonComparator}) on a single fitness component and the group {@code g} of two
 *   constraints.
 */
public class FeasibilityComparatorsTest {
    private static final FitnessComponent COMPONENT = FitnessComponent.named("f");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(COMPONENT));

    private final Constraints constraints = TestConstraints.constraints("g", "g");

    private final TypedEObject objectives = Mockito.mock(TypedEObject.class);

    private FeasibilityValue valueOf(final AbstractFeasibilityComparator comparator, final double fitness,
                                     final double violation) {
        final Fitness canonical = new Fitness(LAYOUT, new double[] {fitness});
        final ViolationRecord record = TestConstraints.record(constraints, violation, 0.0);

        return comparator.toValue(objectives, canonical, record);
    }

    @Nested
    @DisplayName("given the feasibility rules")
    class FeasibilityRules {
        private final FeasibilityComparator comparator = new FeasibilityComparator("g");

        @Test
        public void aFeasibleCandidateIsBetterThanAnInfeasibleOneWithBetterFitness() {
            // given
            final FeasibilityValue feasible = valueOf(comparator, 10.0, 0.0);
            final FeasibilityValue infeasible = valueOf(comparator, 1.0, 0.1);

            // when
            final boolean feasibleIsBetter = feasible.isBetter(infeasible);
            final boolean infeasibleIsBetter = infeasible.isBetter(feasible);

            // then
            Assertions.assertTrue(feasibleIsBetter);
            Assertions.assertFalse(infeasibleIsBetter);
        }

        @Test
        public void aValueWithoutViolationRecordIsRejected() {
            // given
            final Fitness canonical = new Fitness(LAYOUT, new double[] {1.0});

            // when
            final Executable conversion = () -> comparator.toValue(objectives, canonical);

            // then
            Assertions.assertThrows(IllegalStateException.class, conversion);
        }

        @Test
        public void twoFeasibleCandidatesAreComparedByFitness() {
            // given
            final FeasibilityValue better = valueOf(comparator, 1.0, 0.0);
            final FeasibilityValue worse = valueOf(comparator, 2.0, 0.0);

            // when
            final boolean betterIsBetter = better.isBetter(worse);
            final double distance = better.distanceFrom(worse);

            // then
            Assertions.assertTrue(betterIsBetter);
            Assertions.assertEquals(1.0, distance);
        }

        @Test
        public void twoInfeasibleCandidatesAreComparedByViolation() {
            // given
            final FeasibilityValue smallerViolation = valueOf(comparator, 10.0, 0.5);
            final FeasibilityValue largerViolation = valueOf(comparator, 1.0, 2.0);

            // when
            final boolean smallerIsBetter = smallerViolation.isBetter(largerViolation);
            final double distance = smallerViolation.distanceFrom(largerViolation);

            // then
            Assertions.assertTrue(smallerIsBetter);
            Assertions.assertEquals(1.5, distance);
        }

        @Test
        public void twoInfeasibleCandidatesWithTheSameViolationAreEqual() {
            // given
            final FeasibilityValue first = valueOf(comparator, 1.0, 0.5);
            final FeasibilityValue second = valueOf(comparator, 2.0, 0.5);

            // when
            final int comparison = first.compareTo(second);

            // then
            Assertions.assertEquals(0, comparison);
        }
    }

    @Nested
    @DisplayName("given the epsilon-level comparison with epsilon 0.5")
    class EpsilonLevel {
        private final EpsilonComparator comparator = new EpsilonComparator("g", 0.5);

        @Test
        public void aNegativeEpsilonIsRejected() {
            // when
            final Executable creation = () -> new EpsilonComparator("g", -0.1);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aViolationBeyondEpsilonIsWorseThanOneWithinEpsilon() {
            // given
            final FeasibilityValue withinEpsilon = valueOf(comparator, 10.0, 0.25);
            final FeasibilityValue beyondEpsilon = valueOf(comparator, 1.0, 0.75);

            // when
            final boolean withinEpsilonIsBetter = withinEpsilon.isBetter(beyondEpsilon);

            // then
            Assertions.assertTrue(withinEpsilonIsBetter);
        }

        @Test
        public void aViolationUpToEpsilonCountsAsFeasible() {
            // given
            final FeasibilityValue withinEpsilon = valueOf(comparator, 1.0, 0.5);
            final FeasibilityValue feasible = valueOf(comparator, 2.0, 0.0);

            // when
            final boolean withinEpsilonIsBetter = withinEpsilon.isBetter(feasible);

            // then both count as feasible, so the fitness decides
            Assertions.assertTrue(withinEpsilonIsBetter);
        }

        @Test
        public void twoCandidatesWithTheSameViolationAreComparedByFitness() {
            // given
            final FeasibilityValue better = valueOf(comparator, 1.0, 2.0);
            final FeasibilityValue worse = valueOf(comparator, 2.0, 2.0);

            // when
            final boolean betterIsBetter = better.isBetter(worse);

            // then
            Assertions.assertTrue(betterIsBetter);
        }
    }
}
