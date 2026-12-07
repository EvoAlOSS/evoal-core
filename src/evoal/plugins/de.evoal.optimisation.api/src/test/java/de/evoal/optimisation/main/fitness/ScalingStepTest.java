package de.evoal.optimisation.main.fitness;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;

/**
 * The scaling of fitness components by reference values ({@link ScalingStep}) on the components a and b.
 */
public class ScalingStepTest {
    private static final FitnessComponent A = FitnessComponent.named("a");

    private static final FitnessComponent B = FitnessComponent.named("b");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(A, B));

    @Nested
    @DisplayName("given a reference value for one component")
    class OneReference {
        private final ScalingStep step = new ScalingStep(Map.of("a", 4.0));

        @Test
        public void theComponentIsDividedByItsReferenceValue() {
            // given
            final Fitness fitness = new Fitness(LAYOUT, new double[] {2.0, -6.0});

            // when
            final Fitness scaled = step.apply(null, fitness);

            // then
            final double[] values = scaled.values();

            Assertions.assertArrayEquals(new double[] {0.5, -6.0}, values);
        }

        @Test
        public void theLayoutIsKept() {
            // when
            final FitnessLayout layout = step.layout(LAYOUT);

            // then
            Assertions.assertSame(LAYOUT, layout);
        }
    }

    @Nested
    @DisplayName("given invalid reference values")
    class InvalidReferences {
        @Test
        public void aNegativeReferenceIsRejected() {
            // given
            final Map<String, Double> references = Map.of("a", -2.0);

            // when
            final Executable creation = () -> new ScalingStep(references);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void anUndefinedReferenceIsRejected() {
            // given
            final Map<String, Double> references = Map.of("a", Double.NaN);

            // when
            final Executable creation = () -> new ScalingStep(references);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aReferenceForAnUnknownComponentIsRejected() {
            // given
            final Map<String, Double> references = Map.of("c", 1.0);
            final ScalingStep step = new ScalingStep(references);

            // when
            final Executable layout = () -> step.layout(LAYOUT);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, layout);
        }

        @Test
        public void aReferenceOfZeroIsRejected() {
            // given
            final Map<String, Double> references = Map.of("a", 0.0);

            // when
            final Executable creation = () -> new ScalingStep(references);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }
}
