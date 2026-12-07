package de.evoal.optimisation.local_search.main.cooling;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;

@ExtendWith(MockitoExtension.class)
public class GeometricDecreaseFunctionTest {
    @Mock
    private EObject configuration;

    @Mock
    private AttributeEvaluator evaluator;

    @InjectMocks
    private GeometricDecreaseFunction function;

    @Nested
    @DisplayName("given a decrease rate of 0.5")
    class RateOfAHalf {
        @BeforeEach
        public void configure() {
            Mockito.when(evaluator.attributeToDouble(configuration, "decrease-rate"))
                   .thenReturn(0.5);
            function.init(configuration);
        }

        @Test
        public void theValueIsMultipliedByTheRateInEveryIteration() {
            // when
            final double afterTheFirstIteration = function.decrease(8.0, 8.0, 1);
            final double afterTheSecondIteration = function.decrease(afterTheFirstIteration, 8.0, 2);

            // then
            Assertions.assertEquals(4.0, afterTheFirstIteration, 1e-12);
            Assertions.assertEquals(2.0, afterTheSecondIteration, 1e-12);
        }
    }
}
