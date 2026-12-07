package de.evoal.optimisation.main.stopping;

import java.lang.reflect.Field;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.model.StagnationMeasure;

/**
 * The stopping criterion {@link StagnationCriterion}, which stops the run after a number of iterations without
 *   improvement of a measure.
 */
public class StagnationCriterionTest {
    private final EObject configuration = Mockito.mock(EObject.class);

    private final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);

    /**
     * @return A criterion with the measure values of the iterations 0, 1, ... in turn.
     */
    private static StagnationCriterion criterion(final int iterations, final double... values)
            throws ReflectiveOperationException {
        final StagnationCriterion criterion = new StagnationCriterion();
        final Stagnation stagnation = new Stagnation(0.0, 0.0);
        final SequenceMeasure measure = new SequenceMeasure(values);
        inject(criterion, "iterations", iterations);
        inject(criterion, "stagnation", stagnation);
        inject(criterion, "measure", measure);

        return criterion;
    }

    private static void inject(final Object target, final String fieldName, final Object value)
            throws ReflectiveOperationException {
        final Field field = StagnationCriterion.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Iteration iteration(final int number) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);

        return iteration;
    }

    @Nested
    @DisplayName("given a criterion over a sequence of measured values")
    class MeasuredSequence {
        @Test
        public void iterationZeroStartsANewRun() throws ReflectiveOperationException {
            // given: the first run stagnates, the second run starts with a worse value
            final StagnationCriterion criterion = criterion(1, 1.0, 1.0, 9.0, 8.0);
            final Iteration zero = iteration(0);
            final Iteration one = iteration(1);
            criterion.shouldTerminate(zero);
            final boolean firstRunStops = criterion.shouldTerminate(one);

            // when
            final Iteration secondZero = iteration(0);
            final Iteration secondOne = iteration(1);
            final boolean stopsAtZero = criterion.shouldTerminate(secondZero);
            final boolean stopsAtOne = criterion.shouldTerminate(secondOne);

            // then: 9 is the new reference, 8 improves
            Assertions.assertTrue(firstRunStops);
            Assertions.assertFalse(stopsAtZero);
            Assertions.assertFalse(stopsAtOne);
        }

        @Test
        public void theRunStopsAfterTheGivenNumberOfIterationsWithoutImprovement()
                throws ReflectiveOperationException {
            // given: iteration 0 sets 5, iteration 1 improves, then no improvement
            final StagnationCriterion criterion = criterion(3, 5.0, 4.0, 4.0, 4.5, 4.0, 3.0);
            final Iteration zero = iteration(0);
            final Iteration one = iteration(1);
            final Iteration two = iteration(2);
            final Iteration three = iteration(3);
            final Iteration four = iteration(4);

            // when
            final boolean stopsAtZero = criterion.shouldTerminate(zero);
            final boolean stopsAtOne = criterion.shouldTerminate(one);
            final boolean stopsAtTwo = criterion.shouldTerminate(two);
            final boolean stopsAtThree = criterion.shouldTerminate(three);
            final boolean stopsAtFour = criterion.shouldTerminate(four);

            // then
            Assertions.assertFalse(stopsAtZero);
            Assertions.assertFalse(stopsAtOne);
            Assertions.assertFalse(stopsAtTwo);
            Assertions.assertFalse(stopsAtThree);
            Assertions.assertTrue(stopsAtFour);
        }
    }

    @Nested
    @DisplayName("given a configuration with a negative absolute tolerance")
    class NegativeTolerance {
        private final StagnationCriterion criterion = new StagnationCriterion();

        @Test
        public void aNegativeToleranceIsRejected() {
            // when
            final InitializationException exception = Assertions.assertThrows(InitializationException.class,
                                                                              () -> criterion.init(configuration));

            // then
            final String message = exception.getMessage();
            final boolean namesTheTolerance = message.contains("absolute-tolerance");

            Assertions.assertTrue(namesTheTolerance, message);
        }

        @BeforeEach
        public void setUp() throws ReflectiveOperationException {
            inject(criterion, "evaluator", evaluator);
            Mockito.when(evaluator.attributeToInteger(configuration, "iterations")).thenReturn(5);
            Mockito.when(evaluator.attributeToDouble(configuration, "absolute-tolerance")).thenReturn(-1.0);
            Mockito.when(evaluator.attributeToDouble(configuration, "relative-tolerance")).thenReturn(0.0);
        }
    }

    /**
     * Returns the given values in turn.
     */
    private static final class SequenceMeasure implements StagnationMeasure {
        private int next;

        private final double[] values;

        SequenceMeasure(final double... values) {
            this.values = values;
        }

        @Override
        public SequenceMeasure init(final EObject configuration) {
            return this;
        }

        @Override
        public double measure(final Iteration iteration) {
            return values[next++];
        }
    }
}
