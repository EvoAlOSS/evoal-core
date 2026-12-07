package de.evoal.optimisation.local_search.main.accepting;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;

@ExtendWith(MockitoExtension.class)
public class ThresholdAcceptingStrategyTest {
    @Mock
    private EObject configuration;

    @Mock
    private OptimisationValue current;

    @Mock
    private DecreasingFunction decreasingFunction;

    @Mock
    private AttributeEvaluator evaluator;

    @InjectMocks
    private ThresholdAcceptingStrategy strategy;

    /**
     * @return Whether a neighbour is accepted that is neither better nor worse.
     */
    private boolean acceptsEqualNeighbour() {
        final OptimisationValue neighbour = Mockito.mock(OptimisationValue.class);

        return strategy.acceptCandidate(neighbour, current);
    }

    /**
     * @return Whether a neighbour is accepted that is worse by the given distance.
     */
    private boolean acceptsNeighbourWorseBy(final double distance) {
        final OptimisationValueWithDistance neighbour = Mockito.mock(OptimisationValueWithDistance.class);
        Mockito.when(neighbour.distanceFrom(current)).thenReturn(distance);
        Mockito.when(current.isBetter(neighbour)).thenReturn(true);

        return strategy.acceptCandidate(neighbour, current);
    }

    private void initialise(final double initialThreshold) {
        Mockito.when(evaluator.attributeToDouble(configuration, "initial-threshold")).thenReturn(initialThreshold);

        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            factory.when(() -> BeanFactory.createComponentForAttribute(DecreasingFunction.class,
                                                                       configuration,
                                                                       "decreasing-function"))
                   .thenReturn(decreasingFunction);

            strategy.init(configuration);
        }
    }

    @Nested
    @DisplayName("given a threshold of 1")
    class ThresholdOfOne {
        @BeforeEach
        public void initialise() {
            ThresholdAcceptingStrategyTest.this.initialise(1.0);
        }

        @Test
        public void aBetterNeighbourIsAccepted() {
            // given
            final OptimisationValue neighbour = Mockito.mock(OptimisationValue.class);
            Mockito.when(neighbour.isBetter(current)).thenReturn(true);

            // when
            final boolean accepted = strategy.acceptCandidate(neighbour, current);

            // then
            Assertions.assertTrue(accepted);
        }

        @Test
        public void anEqualNeighbourIsAccepted() {
            // when
            final boolean accepted = acceptsEqualNeighbour();

            // then
            Assertions.assertTrue(accepted);
        }

        @Test
        public void anEqualNeighbourWithInfiniteFitnessIsAccepted() {
            // given: the distance of two infinite values is not a number
            final OptimisationValueWithDistance neighbour = Mockito.mock(OptimisationValueWithDistance.class);
            Mockito.lenient()
                   .when(neighbour.distanceFrom(current))
                   .thenReturn(Double.NaN);

            // when
            final boolean accepted = strategy.acceptCandidate(neighbour, current);

            // then
            Assertions.assertTrue(accepted);
        }

        @Test
        public void aNeighbourWorseByLessThanTheThresholdIsAccepted() {
            // when
            final boolean accepted = acceptsNeighbourWorseBy(0.5);

            // then
            Assertions.assertTrue(accepted);
        }

        @Test
        public void aNeighbourWorseByTheThresholdIsRejected() {
            // when
            final boolean accepted = acceptsNeighbourWorseBy(1.0);

            // then
            Assertions.assertFalse(accepted);
        }

        @Test
        public void theThresholdDecreasesAfterEveryIteration() {
            // given
            Mockito.when(decreasingFunction.decrease(1.0, 1.0, 1)).thenReturn(0.8);
            Mockito.when(decreasingFunction.decrease(0.8, 1.0, 2)).thenReturn(0.6);

            // when
            strategy.setIteration(1);
            strategy.setIteration(2);

            // then
            final boolean acceptsBelow = acceptsNeighbourWorseBy(0.59);
            final boolean acceptsAt = acceptsNeighbourWorseBy(0.6);
            Assertions.assertTrue(acceptsBelow);
            Assertions.assertFalse(acceptsAt);
        }
    }

    @Nested
    @DisplayName("given a threshold of 0")
    class ThresholdOfZero {
        @Test
        public void anEqualNeighbourIsRejected() {
            // given
            initialise(0.0);

            // when
            final boolean accepted = acceptsEqualNeighbour();

            // then
            Assertions.assertFalse(accepted);
        }
    }

    @Nested
    @DisplayName("given any configuration")
    class AnyConfiguration {
        @Test
        public void allNeighboursAreOffered() {
            Assertions.assertFalse(strategy.testsSingleNeighbour());
        }

        @Test
        public void aRejectionIsFinal() {
            Assertions.assertTrue(strategy.rejectionIsFinal());
        }
    }
}
