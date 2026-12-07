package de.evoal.optimisation.local_search.main.accepting;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance;

public class ValueDistanceTest {
    private final OptimisationValue current = Mockito.mock(OptimisationValue.class);

    @Nested
    @DisplayName("given values with a distance")
    class WithDistance {
        @Test
        public void theirDistanceIsReturned() {
            // given
            final OptimisationValueWithDistance neighbour = Mockito.mock(OptimisationValueWithDistance.class);
            Mockito.when(neighbour.distanceFrom(current)).thenReturn(2.5);

            // when
            final double distance = ValueDistance.between(neighbour, current);

            // then
            Assertions.assertEquals(2.5, distance);
        }
    }

    @Nested
    @DisplayName("given values without a distance")
    class WithoutDistance {
        @Test
        public void theyAreRejected() {
            // given
            final OptimisationValue neighbour = Mockito.mock(OptimisationValue.class);

            // when
            final Executable between = () -> ValueDistance.between(neighbour, current);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, between);
        }
    }
}
