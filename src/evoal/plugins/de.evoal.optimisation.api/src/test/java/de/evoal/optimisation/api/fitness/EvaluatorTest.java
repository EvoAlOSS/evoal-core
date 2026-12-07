package de.evoal.optimisation.api.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.constraints.ConstraintEvaluation;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.TestConstraints;
import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.model.OptimisationValueComparator;

/**
 * The evaluator ({@link Evaluator}): which inputs it evaluates within the budget and where the violation record of
 *   a candidate goes.
 */
public class EvaluatorTest {
    @Nested
    @DisplayName("given five inputs whose evaluation gives an output each")
    class FiveInputs {
        private final OptimisationValueComparator comparator = Mockito.mock(OptimisationValueComparator.class);

        private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

        private final Evaluator evaluator = new Evaluator(evaluationService,
                                                          new FitnessPipeline(new Goals(List.of()), List.of()),
                                                          comparator);

        private final List<TypedEObject> inputs = new ArrayList<>();

        /**
         * The output of each input, by index.
         */
        private final List<TypedEObject> outputs = new ArrayList<>();

        @Test
        public void anExhaustedBudgetEvaluatesNothing() {
            // given
            final EvaluationBudgetExhaustedException exhaustion =
                    new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 0);
            final OptionalLong noEvaluations = OptionalLong.of(0);
            Mockito.when(evaluationService.remainingEvaluations()).thenReturn(noEvaluations);
            Mockito.when(evaluationService.evaluateAll(inputs)).thenThrow(exhaustion);

            // when
            final BatchEvaluation batch = evaluator.evaluateAll(inputs);

            // then
            final boolean nothingEvaluated = batch.evaluations()
                                                  .isEmpty();
            final EvaluationBudgetExhaustedException reported = batch.exhaustion();

            Assertions.assertTrue(nothingEvaluated);
            Assertions.assertSame(exhaustion, reported);
        }

        @Test
        public void evaluatesAllInputsInTheirOrderWithoutALimit() {
            // given
            final OptionalLong unlimited = OptionalLong.empty();
            Mockito.when(evaluationService.remainingEvaluations()).thenReturn(unlimited);

            // when
            final BatchEvaluation batch = evaluator.evaluateAll(inputs);

            // then
            final boolean exhausted = batch.isExhausted();
            final List<TypedEObject> evaluatedOutputs = batch.evaluations()
                                                             .stream()
                                                             .map(Evaluation::output)
                                                             .toList();

            Assertions.assertFalse(exhausted);
            Assertions.assertEquals(outputs, evaluatedOutputs);
            Assertions.assertDoesNotThrow(batch::rethrowExhaustion);
        }

        @Test
        public void evaluatesTheInputsThatTheBudgetCovers() {
            // given
            final EvaluationBudgetExhaustedException exhaustion =
                    new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 3);
            final List<TypedEObject> coveredInputs = inputs.subList(0, 3);
            final List<TypedEObject> uncoveredInputs = inputs.subList(3, 5);
            final OptionalLong threeEvaluations = OptionalLong.of(3);
            Mockito.when(evaluationService.remainingEvaluations()).thenReturn(threeEvaluations);
            Mockito.when(evaluationService.evaluateAll(uncoveredInputs)).thenThrow(exhaustion);

            // when
            final BatchEvaluation batch = evaluator.evaluateAll(inputs);

            // then
            final List<TypedEObject> coveredOutputs = outputs.subList(0, 3);
            final List<TypedEObject> evaluatedOutputs = batch.evaluations()
                                                             .stream()
                                                             .map(Evaluation::output)
                                                             .toList();
            final EvaluationBudgetExhaustedException reported = batch.exhaustion();
            final EvaluationBudgetExhaustedException rethrown =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class, batch::rethrowExhaustion);

            Mockito.verify(evaluationService).evaluateAll(coveredInputs);
            Assertions.assertEquals(coveredOutputs, evaluatedOutputs);
            Assertions.assertSame(exhaustion, reported);
            Assertions.assertSame(exhaustion, rethrown);
        }

        /**
         * The output of an input.
         */
        private TypedEObject outputOf(final TypedEObject input) {
            final int index = inputs.indexOf(input);

            return outputs.get(index);
        }

        @BeforeEach
        public void setUp() {
            for(int i = 0; i < 5; ++i) {
                final TypedEObject input = Mockito.mock(TypedEObject.class, "input-" + i);
                final TypedEObject output = Mockito.mock(TypedEObject.class, "output-" + i);
                inputs.add(input);
                outputs.add(output);
            }

            Mockito.when(evaluationService.evaluateAll(Mockito.any())).thenAnswer(invocation -> {
                final List<TypedEObject> batch = invocation.getArgument(0);

                return batch.stream()
                            .map(this::outputOf)
                            .toList();
            });
            Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any()))
                   .thenAnswer(invocation -> Mockito.mock(OptimisationValue.class));
        }

        @Test
        public void theViolationRecordReachesThePipelineTheComparatorAndTheEvaluation() {
            // given
            final Constraints constraints = TestConstraints.constraints("g");
            final ConstraintEvaluation constraintEvaluation = new ConstraintEvaluation();
            constraintEvaluation.setUp(constraints, (constraint, input, objectives) -> 2.0);

            final List<ViolationRecord> seenByPipeline = new ArrayList<>();
            final FitnessStep recordingStep = (context, current) -> {
                final ViolationRecord violations = context.violations();
                seenByPipeline.add(violations);

                return current;
            };
            final FitnessPipeline pipeline = new FitnessPipeline(new Goals(List.of()), List.of(recordingStep));
            final Evaluator withConstraints =
                    new Evaluator(evaluationService, constraintEvaluation, pipeline, comparator);
            final TypedEObject input = inputs.get(0);
            final TypedEObject output = outputs.get(0);
            Mockito.when(evaluationService.evaluate(input)).thenReturn(output);

            // when
            final Evaluation evaluation = withConstraints.evaluate(input);

            // then
            final ViolationRecord violations = evaluation.violations();
            final double violation = violations.violation("g");
            final ViolationRecord seen = seenByPipeline.get(0);
            final long numberOfEvaluations = constraintEvaluation.numberOfEvaluations();

            Assertions.assertEquals(2.0, violation);
            Assertions.assertSame(violations, seen);
            Mockito.verify(comparator)
                   .toValue(Mockito.eq(output), Mockito.any(), Mockito.same(violations));
            Assertions.assertEquals(1, numberOfEvaluations);
            Mockito.verify(evaluationService).evaluate(input);
        }
    }
}
