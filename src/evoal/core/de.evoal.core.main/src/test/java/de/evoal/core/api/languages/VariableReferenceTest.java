package de.evoal.core.api.languages;

import java.util.Map;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.util.Switch;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;

import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.languages.base.DynamicSwitch;
import de.evoal.core.main.interpreter.LiteralSwitch;

/**
 * Tests the values of references to a variable (#397): only the interpreter of a program knows
 *   them.
 */
public class VariableReferenceTest {
    private final ValueDefinitionReference reference = ExpressionsFactory.eINSTANCE.createValueDefinitionReference();

    private final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();

    @BeforeEach
    public void referToTheVariable() {
        variable.setName("i");
        reference.setDefinition(variable);
    }

    @Nested
    @DisplayName("given the interpreter of a program")
    public class GivenAProgram {
        private final InterpreterState state = new InterpreterState();

        @Test
        public void aVariableHasItsValue() {
            // given
            state.put(variable, 3);
            final LiteralSwitch interpreter = new LiteralSwitch(state);

            // when
            final Object value = interpreter.doSwitch(reference);

            // then
            Assertions.assertEquals(3, value);
        }

        @Test
        public void aVariableWithoutAValueIsRejectedWithItsName() {
            // given
            final LiteralSwitch interpreter = new LiteralSwitch(state);

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> interpreter.doSwitch(reference));

            // then
            Assertions.assertEquals("The variable 'i' has no value.", error.getMessage());
        }
    }

    @Nested
    @DisplayName("given an evaluator without a program")
    public class GivenNoProgram {
        private static Stream<Switch<Object>> evaluators() {
            return Stream.of(new ConstantEvaluator(), new DynamicSwitch(Map.of(), Map.of()), new ValueConverter());
        }

        @ParameterizedTest
        @MethodSource("evaluators")
        public void aVariableIsRejectedWithItsName(final Switch<Object> evaluator) {
            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> evaluator.doSwitch(reference));

            // then
            Assertions.assertEquals("The variable 'i' has no value here. Variables and pipelines can only be used in "
                                    + "statements, not in the attributes of their steps.", error.getMessage());
        }
    }
}
