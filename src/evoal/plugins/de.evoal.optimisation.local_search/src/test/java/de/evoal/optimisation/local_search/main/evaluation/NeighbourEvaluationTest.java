package de.evoal.optimisation.local_search.main.evaluation;

import java.lang.reflect.Field;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.FitnessCalculation;

/**
 * The components of {@code 'neighbour-evaluation'}: {@link SequentialEvaluation} and {@link BlockEvaluation}.
 */
public class NeighbourEvaluationTest {
    private final EObject configuration = Mockito.mock(EObject.class);

    private final Evaluator evaluator = Mockito.mock(Evaluator.class);

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Nested
    @DisplayName("given a configured 'block-evaluation' with a 'block-size' of 4")
    class Blocks {
        private final BlockEvaluation component = new BlockEvaluation();

        private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

        @BeforeEach
        public void configure() throws Exception {
            final AttributeEvaluator attributes = Mockito.mock(AttributeEvaluator.class);
            Mockito.when(attributes.attributeToInteger(configuration, "block-size")).thenReturn(4);
            inject(component, "evaluator", attributes);
            inject(component, "recorder", recorder);

            component.init(configuration);
        }

        @Test
        public void itDefinesTheDiscardedPropertyOnce() {
            // then
            Mockito.verify(recorder).defineProperty(Mockito.eq(EvaluateCandidates.DISCARDED),
                                                    Mockito.any(),
                                                    Mockito.any(),
                                                    Mockito.anyBoolean(),
                                                    Mockito.anyString());
            Mockito.verify(recorder, Mockito.never()).defineProperty(Mockito.any(PropertyDefinition.class));
        }

        @Test
        public void itsStepEvaluatesInBlocks() {
            // when
            final FitnessCalculation step = component.evaluationStep(evaluator, (state, candidate) -> true);

            // then
            final String description = step.description();

            Assertions.assertEquals("evaluate the offered candidates in blocks until one is accepted", description);
        }
    }

    @Nested
    @DisplayName("given a 'sequential-evaluation'")
    class Sequential {
        private final SequentialEvaluation component = new SequentialEvaluation().init(configuration);

        @Test
        public void itReadsNothingFromItsConfiguration() {
            Mockito.verifyNoInteractions(configuration);
        }

        @Test
        public void itsStepEvaluatesOneNeighbourAtATime() {
            // when
            final FitnessCalculation step = component.evaluationStep(evaluator, (state, candidate) -> true);

            // then
            final String description = step.description();

            Assertions.assertEquals("evaluate the offered candidates until one is accepted", description);
        }
    }
}
