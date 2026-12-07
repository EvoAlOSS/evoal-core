package de.evoal.optimisation.main.fitness;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.TestConstraints;
import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.fitness.ChangesUnits;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.FitnessLayout;

/**
 * The static penalty {@link ConstraintPenaltyStep}.
 */
public class ConstraintPenaltyStepTest {
    private static final FitnessComponent F1 = FitnessComponent.named("f1");

    private static final FitnessComponent F2 = FitnessComponent.named("f2");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(F1, F2));

    private final Constraints constraints = TestConstraints.constraints("strict", "vague", "strict");

    private static FitnessContext context(final ViolationRecord violations) {
        return new FitnessContext(null, null, null, violations);
    }

    @Nested
    @DisplayName("given a penalty with weight 10 on the group 'strict'")
    class Penalty {
        private final Fitness fitness = new Fitness(LAYOUT, new double[] {1.0, 2.0});

        private final ConstraintPenaltyStep step = new ConstraintPenaltyStep("strict", 10.0);

        @Test
        public void aFeasibleCandidateKeepsItsFitness() {
            // given: only the other group is violated
            final ViolationRecord violations = TestConstraints.record(constraints, 0.0, 100.0, 0.0);
            final FitnessContext fitnessContext = context(violations);

            // when
            final Fitness penalised = step.apply(fitnessContext, fitness);

            // then
            Assertions.assertSame(fitness, penalised);
        }

        @Test
        public void thePenaltyChangesTheUnits() {
            // when
            final Object penalty = step;

            // then
            Assertions.assertInstanceOf(ChangesUnits.class, penalty);
        }

        @Test
        public void theWeightedViolationIsAddedToEveryComponent() {
            // given
            final ViolationRecord violations = TestConstraints.record(constraints, 0.5, 100.0, 0.25);
            final FitnessContext fitnessContext = context(violations);

            // when
            final Fitness penalised = step.apply(fitnessContext, fitness);

            // then
            final double[] values = penalised.values();
            final FitnessLayout layout = penalised.layout();

            Assertions.assertArrayEquals(new double[] {8.5, 9.5}, values);
            Assertions.assertEquals(LAYOUT, layout);
        }
    }

    @Nested
    @DisplayName("given an invalid configuration")
    class Invalid {
        @Test
        public void anUnknownGroupIsRejectedWhenApplied() {
            // given
            final ConstraintPenaltyStep step = new ConstraintPenaltyStep("unknown", 1.0);
            final Fitness fitness = new Fitness(LAYOUT, new double[] {1.0, 2.0});
            final ViolationRecord violations = TestConstraints.record(constraints, 0.0, 0.0, 0.0);
            final FitnessContext fitnessContext = context(violations);

            // when
            final Executable application = () -> step.apply(fitnessContext, fitness);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, application);
        }

        @Test
        public void aWeightOfZeroIsRejected() {
            // when
            final Executable creation = () -> new ConstraintPenaltyStep("strict", 0.0);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }
}
