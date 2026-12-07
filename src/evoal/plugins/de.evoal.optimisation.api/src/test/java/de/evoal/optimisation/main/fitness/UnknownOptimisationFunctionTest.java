package de.evoal.optimisation.main.fitness;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;

/**
 * The placeholder {@code 'unknown-function'}.
 */
public class UnknownOptimisationFunctionTest {
    @Nested
    @DisplayName("given the unknown function")
    class UnknownFunction {
        private final UnknownOptimisationFunction function = new UnknownOptimisationFunction();

        @Test
        public void anEvaluationFailsAndNamesTheSurrogate() {
            // given
            final TypedEObject candidate = Mockito.mock(TypedEObject.class);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> function.evaluate(candidate));

            // then
            final String message = e.getMessage();
            final boolean namesTheSurrogate = message.contains("surrogate");
            Assertions.assertTrue(namesTheSurrogate, message);
        }
    }
}
