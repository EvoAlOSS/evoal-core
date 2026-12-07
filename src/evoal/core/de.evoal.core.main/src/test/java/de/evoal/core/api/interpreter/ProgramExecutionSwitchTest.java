package de.evoal.core.api.interpreter;

import java.util.stream.Stream;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Answers;
import org.mockito.Mockito;

import de.evoal.languages.v202704.execution.ForStatement;

public class ProgramExecutionSwitchTest {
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
