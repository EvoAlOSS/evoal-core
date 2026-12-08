package de.evoal.pipeline.impl.components.functions;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.utils.EvoAlEvaluationException;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineFactory;

/**
 * The arguments that {@code execute} rejects: anything but a pipeline or an array of steps.
 */
public class ExecuteFunctionTest {
    private static EvoAlEvaluationException assertRejected(final Object... arguments) {
        final ExecuteFunction function = new ExecuteFunction();
        final InterpreterState state = new InterpreterState();

        return Assertions.assertThrows(EvoAlEvaluationException.class, () -> function.call(state, arguments));
    }

    @Test
    public void aNumberIsRejected() {
        // when
        final EvoAlEvaluationException e = assertRejected(1);

        // then
        Assertions.assertTrue(e.getMessage().endsWith("but got [1]."), e.getMessage());
    }

    @Test
    public void anArrayOfPipelinesIsRejectedWithTheirNames() {
        // given
        final PipelineDefinition pipeline = PipelineFactory.eINSTANCE.createPipelineDefinition();
        pipeline.setName("validation");

        // when
        final EvoAlEvaluationException e = assertRejected(List.of(pipeline));

        // then
        Assertions.assertTrue(e.getMessage().startsWith("execute needs one pipeline or an array of steps"),
                              e.getMessage());
        Assertions.assertTrue(e.getMessage().endsWith("but got [[pipeline 'validation']]."), e.getMessage());
    }

    @Test
    public void noArgumentIsRejected() {
        // when
        final EvoAlEvaluationException e = assertRejected();

        // then
        Assertions.assertTrue(e.getMessage().endsWith("but got []."), e.getMessage());
    }
}
