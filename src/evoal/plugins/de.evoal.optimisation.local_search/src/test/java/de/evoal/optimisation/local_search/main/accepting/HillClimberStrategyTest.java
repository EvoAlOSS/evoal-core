package de.evoal.optimisation.local_search.main.accepting;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

public class HillClimberStrategyTest {
    private final OptimisationValue current = Mockito.mock(OptimisationValue.class);
    private final OptimisationValue neighbour = Mockito.mock(OptimisationValue.class);
    private final HillClimberStrategy strategy = new HillClimberStrategy();

    @Test
    public void aRejectionIsFinal() {
        Assertions.assertTrue(strategy.rejectionIsFinal());
    }

    @Test
    public void allNeighboursAreOffered() {
        Assertions.assertFalse(strategy.testsSingleNeighbour());
    }

    @Nested
    @DisplayName("given a better neighbour")
    class BetterNeighbour {
        @Test
        public void itIsAccepted() {
            // given
            Mockito.when(neighbour.isBetter(current)).thenReturn(true);

            // when
            final boolean accepted = strategy.acceptCandidate(neighbour, current);

            // then
            Assertions.assertTrue(accepted);
        }
    }

    @Nested
    @DisplayName("given a neighbour that is not better")
    class OtherNeighbour {
        @Test
        public void itIsRejected() {
            // given
            Mockito.when(neighbour.isBetter(current)).thenReturn(false);

            // when
            final boolean accepted = strategy.acceptCandidate(neighbour, current);

            // then
            Assertions.assertFalse(accepted);
        }
    }
}
