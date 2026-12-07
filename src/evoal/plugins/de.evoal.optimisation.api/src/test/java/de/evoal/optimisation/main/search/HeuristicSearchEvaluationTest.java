package de.evoal.optimisation.main.search;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * The check of the number of runs of {@link HeuristicSearchEvaluation}.
 */
public class HeuristicSearchEvaluationTest {
    /**
     * @return An application whose {@code optimisation:evaluation-iterations} is the given number.
     */
    private static HeuristicSearchEvaluation evaluationWithIterations(final int iterations) throws Exception {
        final HeuristicSearchEvaluation evaluation = new HeuristicSearchEvaluation();
        final Field field = HeuristicSearchEvaluation.class.getDeclaredField("iterations");
        field.setAccessible(true);
        field.set(evaluation, iterations);

        return evaluation;
    }

    @Nested
    @DisplayName("given fewer than one run per target")
    class TooFewIterations {
        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        public void theRunIsRejectedWithTheNameOfTheParameter(final int iterations) throws Exception {
            // given
            final HeuristicSearchEvaluation evaluation = evaluationWithIterations(iterations);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, evaluation::run);

            // then
            final String message = e.getMessage();
            final boolean namesTheParameter = message.contains(OptimisationBlackboardEntries.EVALUATION_ITERATIONS);
            Assertions.assertTrue(namesTheParameter, message);
        }
    }
}
