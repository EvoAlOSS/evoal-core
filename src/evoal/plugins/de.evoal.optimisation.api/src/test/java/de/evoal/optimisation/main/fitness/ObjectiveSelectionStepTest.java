package de.evoal.optimisation.main.fitness;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;

/**
 * The selection of one objective ({@link ObjectiveSelectionStep}) from a fitness of the components a and b.
 */
public class ObjectiveSelectionStepTest {
    private static final FitnessComponent A = FitnessComponent.named("a");

    private static final FitnessComponent B = FitnessComponent.named("b");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(A, B));

    @Nested
    @DisplayName("given the selection of the objective b")
    class KnownObjective {
        private final ObjectiveSelectionStep step = new ObjectiveSelectionStep("b");

        @Test
        public void theFitnessOfTheSelectedComponentIsKept() {
            // given
            final Fitness fitness = new Fitness(LAYOUT, new double[] {1.0, -2.0});

            // when
            final Fitness selected = step.apply(null, fitness);

            // then
            final double[] values = selected.values();
            final FitnessLayout expectedLayout = step.layout(LAYOUT);
            final FitnessLayout layout = selected.layout();

            Assertions.assertArrayEquals(new double[] {-2.0}, values);
            Assertions.assertEquals(expectedLayout, layout);
        }

        @Test
        public void theLayoutHasTheSelectedComponentOnly() {
            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            final List<FitnessComponent> expected = List.of(B);
            final List<FitnessComponent> components = layout.components();

            Assertions.assertEquals(expected, components);
        }
    }

    @Nested
    @DisplayName("given the selection of the unknown objective c")
    class UnknownObjective {
        private final ObjectiveSelectionStep step = new ObjectiveSelectionStep("c");

        @Test
        public void anUnknownObjectiveIsRejected() {
            // when
            final Executable layout = () -> step.layout(LAYOUT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, layout);
        }
    }
}
