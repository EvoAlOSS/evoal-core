package de.evoal.optimisation.local_search.main.accepting;

import java.util.random.RandomGenerator;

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
import de.evoal.core.api.random.RandomService;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.local_search.api.cooling.DecreasingFunction;
import de.evoal.optimisation.local_search.api.probability.AcceptanceProbabilityFunction;

@ExtendWith(MockitoExtension.class)
public class SimulatedAnnealingStrategyTest {
    @Mock
    private AcceptanceProbabilityFunction acceptanceProbability;

    @Mock
    private OptimisationValue candidate;

    @Mock
    private EObject configuration;

    @Mock
    private OptimisationValue current;

    @Mock
    private DecreasingFunction decreasingFunction;

    @Mock
    private AttributeEvaluator evaluator;

    @Mock
    private RandomGenerator random;

    @Mock
    private RandomService randomService;

    @InjectMocks
    private SimulatedAnnealingStrategy strategy;

    @Nested
    @DisplayName("given an initial temperature of 10")
    class InitialTemperatureOfTen {
        @BeforeEach
        public void initialise() {
            Mockito.when(evaluator.attributeToDouble(configuration, "initial-temperature")).thenReturn(10.0);
            Mockito.when(randomService.random(SimulatedAnnealingStrategy.NAME + "@/")).thenReturn(random);

            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponentForAttribute(AcceptanceProbabilityFunction.class,
                                                                           configuration,
                                                                           "acceptance-probability"))
                       .thenReturn(acceptanceProbability);
                factory.when(() -> BeanFactory.createComponentForAttribute(DecreasingFunction.class,
                                                                           configuration,
                                                                           "decreasing-function"))
                       .thenReturn(decreasingFunction);

                strategy.init(configuration);
            }
        }

        @Test
        public void aNeighbourIsAcceptedIfTheRandomNumberIsBelowTheProbability() {
            // given
            Mockito.when(acceptanceProbability.apply(current, candidate, 10.0)).thenReturn(0.5);
            Mockito.when(random.nextDouble()).thenReturn(0.49);

            // when
            final boolean accepted = strategy.acceptCandidate(candidate, current);

            // then
            Assertions.assertTrue(accepted);
        }

        @Test
        public void aNeighbourIsRejectedIfTheRandomNumberIsTheProbability() {
            // given
            Mockito.when(acceptanceProbability.apply(current, candidate, 10.0)).thenReturn(0.5);
            Mockito.when(random.nextDouble()).thenReturn(0.5);

            // when
            final boolean accepted = strategy.acceptCandidate(candidate, current);

            // then
            Assertions.assertFalse(accepted);
        }

        @Test
        public void aProbabilityOfZeroNeverAccepts() {
            // given
            Mockito.when(acceptanceProbability.apply(current, candidate, 10.0)).thenReturn(0.0);
            Mockito.when(random.nextDouble()).thenReturn(0.0);

            // when
            final boolean accepted = strategy.acceptCandidate(candidate, current);

            // then
            Assertions.assertFalse(accepted);
        }

        @Test
        public void theTemperatureDecreasesAfterEveryIteration() {
            // given
            Mockito.when(decreasingFunction.decrease(10.0, 10.0, 1)).thenReturn(8.0);
            Mockito.when(decreasingFunction.decrease(8.0, 10.0, 2)).thenReturn(6.0);

            // when
            strategy.setIteration(1);
            strategy.setIteration(2);
            strategy.acceptCandidate(candidate, current);

            // then
            Mockito.verify(acceptanceProbability).apply(current, candidate, 6.0);
        }
    }

    @Nested
    @DisplayName("given any configuration")
    class AnyConfiguration {
        @Test
        public void aRejectionIsNotFinal() {
            Assertions.assertFalse(strategy.rejectionIsFinal());
        }

        @Test
        public void aSingleNeighbourIsTestedPerIteration() {
            Assertions.assertTrue(strategy.testsSingleNeighbour());
        }
    }
}
