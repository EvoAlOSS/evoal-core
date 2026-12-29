package de.evoal.optimisation.main.stopping;

import java.lang.reflect.Field;
import java.util.OptionalLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

/**
 * The stopping criterion {@link IterationCountCriterion}, which stops the run after a maximum number of
 *   iterations.
 */
@ExtendWith(MockitoExtension.class)
public class IterationCountCriterionTest {
    @Mock
    private EObject configuration;

    private final IterationCountCriterion criterion = new IterationCountCriterion();

    @Mock
    private AttributeEvaluator evaluator;

    private static Iteration iteration(final int number) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);
        return iteration;
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        final Field field = IterationCountCriterion.class.getDeclaredField("evaluator");
        field.setAccessible(true);
        field.set(criterion, evaluator);
    }

    @Nested
    @DisplayName("given a maximum of 10 iterations")
    class TenIterations {
        @BeforeEach
        public void setUp() throws InitializationException {
            Mockito.when(evaluator.attributeToInteger(configuration, "maximum-iterations"))
                   .thenReturn(10);
            criterion.init(configuration);
        }

        @Test
        public void theIterationMaximumIsTen() {
            // when
            final OptionalLong maximum = criterion.maximumIteration();

            // then
            Assertions.assertEquals(OptionalLong.of(10), maximum);
        }

        @Test
        public void theRunContinuesAfterTheInitialIteration() {
            // given
            final Iteration iteration = iteration(0);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @Test
        public void theRunContinuesBeforeTheLastIteration() {
            // given
            final Iteration iteration = iteration(9);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @Test
        public void theRunTerminatesAfterTheLastIteration() {
            // given
            final Iteration iteration = iteration(10);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }
    }

    @Nested
    @DisplayName("given a maximum of 0 iterations")
    class NoIterations {
        @BeforeEach
        public void setUp() throws InitializationException {
            Mockito.when(evaluator.attributeToInteger(configuration, "maximum-iterations"))
                   .thenReturn(0);
            criterion.init(configuration);
        }

        @Test
        public void theIterationMaximumIsZero() {
            // when
            final OptionalLong maximum = criterion.maximumIteration();

            // then
            Assertions.assertEquals(OptionalLong.of(0), maximum);
        }

        @Test
        public void theRunTerminatesAfterTheInitialIteration() {
            // given
            final Iteration iteration = iteration(0);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }
    }
}
