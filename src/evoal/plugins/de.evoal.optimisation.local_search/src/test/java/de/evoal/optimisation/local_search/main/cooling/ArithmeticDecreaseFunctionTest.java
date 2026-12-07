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
public class ArithmeticDecreaseFunctionTest {
    @Mock
    private EObject configuration;

    @Mock
    private AttributeEvaluator evaluator;

    @InjectMocks
    private ArithmeticDecreaseFunction function;

    @Nested
    @DisplayName("given a rate of 0.5")
    class RateOfAHalf {
        @BeforeEach
        public void configure() {
            Mockito.when(evaluator.attributeToDouble(configuration, "rate"))
                   .thenReturn(0.5);
            function.init(configuration);
        }

        @Test
        public void theValueDecreasesByTheRateInEveryIteration() {
            // when
            final double afterTheFirstIteration = function.decrease(5.0, 5.0, 1);
            final double afterTheSecondIteration = function.decrease(afterTheFirstIteration, 5.0, 2);

            // then
            Assertions.assertEquals(4.5, afterTheFirstIteration, 1e-12);
            Assertions.assertEquals(4.0, afterTheSecondIteration, 1e-12);
        }

        @Test
        public void theValueDoesNotFallBelowZero() {
            // when
            final double value = function.decrease(0.2, 5.0, 10);

            // then
            Assertions.assertEquals(0.0, value);
        }
    }
}
