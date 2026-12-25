package de.evoal.pipeline.api.values;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.interpreter.InterpreterState;

/**
 * The named values of {@link PipelineValues}.
 */
public class PipelineValuesTest {
    @Nested
    @DisplayName("given a program with a loop body")
    class ProgramWithALoopBody {
        private final InterpreterState program = new InterpreterState();

        private final InterpreterState loopBody = new InterpreterState(program);

        @Test
        public void valuesLiveInTheOutermostState() {
            // when
            PipelineValues.of(loopBody).put("a", 1);

            // then
            Assertions.assertSame(PipelineValues.of(program), PipelineValues.of(loopBody));
            Assertions.assertEquals(1, PipelineValues.of(program).get("a"));
        }
    }

    @Nested
    @DisplayName("given the values of a program")
    class ValuesOfAProgram {
        private final PipelineValues values = PipelineValues.of(new InterpreterState());

        @Test
        public void aNameMayBeSetOncePerExecution() {
            // given
            values.beginExecution();
            values.put("a", 1);

            // when
            Assertions.assertThrows(IllegalStateException.class, () -> values.put("a", 2));
            values.beginExecution();
            values.put("a", 3);

            // then
            Assertions.assertEquals(3, values.get("a"));
        }

        @Test
        public void anUnknownNameIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> values.get("b"));

            // then
            Assertions.assertTrue(e.getMessage().contains("'b'"), e.getMessage());
        }
    }
}
