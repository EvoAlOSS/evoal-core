package de.evoal.pipeline.impl.components.functions;

import java.util.List;

import org.eclipse.emf.ecore.EClass;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.utils.EvoAlEvaluationException;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineFactory;
import de.evoal.models.v202704.pipeline.PipelineStep;

/**
 * The function {@code execute}: it rejects anything but a pipeline or an array of steps, and it
 *   does nothing for empty pipelines.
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

    @Nested
    @DisplayName("given an empty pipeline")
    public class GivenAnEmptyPipeline {
        private final PipelineDefinition empty = PipelineFactory.eINSTANCE.createPipelineDefinition();

        @Test
        public void anArrayOfItDoesNothing() {
            // given
            final PipelineStep step = stepOf(empty);

            // when, then
            assertDoesNothing(List.of(step));
        }

        @Test
        public void aPipelineOfItDoesNothing() {
            // given
            final PipelineStep step = stepOf(empty);
            final PipelineDefinition nested = PipelineFactory.eINSTANCE.createPipelineDefinition();
            nested.getSteps()
                  .add(step);

            // when, then
            assertDoesNothing(nested);
        }

        private void assertDoesNothing(final Object argument) {
            final DataDescriptionModule data = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/data.ddl");
            final EClass type = new EClassProvider().eClassFor(data);
            final Space space = new Space(type);
            final InterpreterState state = new InterpreterState();
            state.setSpace(space);

            final ExecuteFunction function = new ExecuteFunction();
            final Object[] arguments = {argument};

            Assertions.assertDoesNotThrow(() -> function.call(state, arguments));
        }

        @Test
        public void itDoesNothing() {
            // when, then
            assertDoesNothing(empty);
        }

        private PipelineStep stepOf(final PipelineDefinition pipeline) {
            final PipelineStep step = PipelineFactory.eINSTANCE.createPipelineStep();
            step.setDefinition(pipeline);

            return step;
        }
    }
}
