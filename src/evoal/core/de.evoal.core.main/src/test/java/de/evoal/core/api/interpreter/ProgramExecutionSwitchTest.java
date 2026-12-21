package de.evoal.core.api.interpreter;

import java.util.List;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Answers;
import org.mockito.Mockito;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.ForStatement;

public class ProgramExecutionSwitchTest {
    @Nested
    @DisplayName("given a call of a function with integer parameters")
    public class GivenIntParameters {
        @Test
        public void theFractionOfADivisionOfIntegersIsCut() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    module test {
                        def real 'f'(integer 'n', real 'r', array integer 'ns', real 'x');
                        const real 'probe' := 'f'(5 / 2, 5 / 2, [5 / 2, 1], 5 / 2);
                    }
                    """);
            final Call call = (Call) module.getConstants().getFirst().getValue();

            // when
            final Object[] arguments = new ProgramExecutionSwitch(new InterpreterState()).argumentsOf(call);

            // then
            Assertions.assertEquals(List.of(2, 2.5, List.of(2, 1), 2.5), List.of(arguments));
        }
    }

    @Nested
    @DisplayName("given a for loop whose body fails")
    public class GivenAFailingLoopBody {
        private final ForStatement loop = Mockito.mock(ForStatement.class, Answers.RETURNS_MOCKS);

        private final InterpreterState state = new InterpreterState();

        /**
         * Runs the range as two elements and fails in the body.
         */
        private final ProgramExecutionSwitch execution = new ProgramExecutionSwitch(state) {
            @Override
            public Object doSwitch(final EObject object) {
                if(object == loop.getRange()) {
                    return Stream.of(1, 2);
                }

                throw new IllegalStateException("The body fails.");
            }
        };

        @Test
        public void theStateBeforeTheLoopIsRestored() {
            // given
            final InterpreterState before = execution.context;

            // when
            Assertions.assertThrows(IllegalStateException.class, () -> execution.caseForStatement(loop));

            // then
            Assertions.assertSame(before, execution.context);
        }
    }
}
