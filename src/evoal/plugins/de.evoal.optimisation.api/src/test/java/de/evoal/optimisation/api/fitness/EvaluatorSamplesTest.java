package de.evoal.optimisation.api.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationStrategy;
import de.evoal.optimisation.api.evaluation.SampleAggregation;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.main.evaluation.BestConfidenceBound;
import de.evoal.optimisation.main.evaluation.BestCurrentEstimate;
import de.evoal.optimisation.main.evaluation.ReEvaluation;
import de.evoal.optimisation.main.evaluation.Resampling;
import de.evoal.optimisation.main.fitness.WeightedSumStep;

/**
 * The evaluator with evaluation strategies of several samples. The service returns the
 *   objectives {@code y = n} and {@code z = 10 n} for its n-th call (from 0), so the samples
 *   of a candidate show which calls they came from.
 */
public class EvaluatorSamplesTest {
    /**
     * The inputs of the calls of the service, in their order.
     */
    private final List<TypedEObject> calls = new ArrayList<>();

    private final OptimisationValueComparator comparator = Mockito.mock(OptimisationValueComparator.class);

    private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

    private final List<TypedEObject> inputs = new ArrayList<>();

    private final FitnessPipeline pipeline = new FitnessPipeline(new Goals(List.of()), List.of());

    private OptionalLong remaining = OptionalLong.empty();

    /**
     * Answers {@link EvaluationService#evaluate} with the single output of a batch of the input.
     */
    private TypedEObject evaluateOne(final InvocationOnMock invocation) {
        final TypedEObject input = invocation.getArgument(0);
        final List<TypedEObject> batch = List.of(input);

        return evaluationService.evaluateAll(batch)
                                .getFirst();
    }

    private Evaluator evaluatorWith(final EvaluationStrategy strategy) {
        return new Evaluator(evaluationService, pipeline, comparator, strategy);
    }

    /**
     * Answers {@link EvaluationService#evaluateAll} with the objectives {@code y = n} and {@code z = 10 n} for the
     *   n-th call, and fails when the batch is larger than the remaining evaluations.
     */
    private List<TypedEObject> numberedOutputs(final InvocationOnMock invocation) {
        final List<TypedEObject> batch = invocation.getArgument(0);
        if(remaining.isPresent() && batch.size() > remaining.getAsLong()) {
            throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 0);
        }

        final List<TypedEObject> outputs = new ArrayList<>();
        for(final TypedEObject input : batch) {
            final int call = calls.size();
            calls.add(input);
            final TypedEObject output = ObjectiveSamplesTest.objectives(call, 10.0 * call);
            outputs.add(output);
        }
        if(remaining.isPresent()) {
            final long left = remaining.getAsLong() - batch.size();
            remaining = OptionalLong.of(left);
        }

        return outputs;
    }

    @BeforeEach
    public void numberTheCalls() {
        for(int i = 0; i < 3; ++i) {
            final TypedEObject input = Mockito.mock(TypedEObject.class, "input-" + i);
            inputs.add(input);
        }

        Mockito.when(evaluationService.evaluateAll(Mockito.any())).thenAnswer(this::numberedOutputs);
        Mockito.when(evaluationService.evaluate(Mockito.any())).thenAnswer(this::evaluateOne);
        Mockito.when(evaluationService.remainingEvaluations()).thenAnswer(invocation -> remaining);
        Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any()))
               .thenAnswer(invocation -> Mockito.mock(OptimisationValue.class));
    }

    private static List<Object> values(final List<TypedEObject> samples) {
        return samples.stream()
                      .map(sample -> sample.eGet(ObjectiveSamplesTest.Y))
                      .toList();
    }

    @Nested
    @DisplayName("given resampling with 3 samples")
    class ResamplingWithThreeSamples {
        private final Evaluator evaluator = evaluatorWith(new Resampling(3, SampleAggregation.MEAN));

        @Test
        public void aCutOffBudgetNeverSplitsTheSamplesOfACandidate() {
            // given
            remaining = OptionalLong.of(7);

            // when
            final BatchEvaluation batch = evaluator.evaluateAll(inputs);

            // then: 2 candidates with 3 samples each, the third would need 3 of the last 1
            final int numberOfEvaluations = batch.evaluations()
                                                 .size();
            final int numberOfCalls = calls.size();
            final boolean exhausted = batch.isExhausted();

            Assertions.assertEquals(2, numberOfEvaluations);
            Assertions.assertEquals(6, numberOfCalls);
            Assertions.assertTrue(exhausted);
        }

        @Test
        public void aSingleCandidateBeyondTheBudgetIsNotEvaluated() {
            // given
            remaining = OptionalLong.of(2);
            final TypedEObject input = inputs.get(0);

            // when
            final Executable evaluation = () -> evaluator.evaluate(input);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, evaluation);

            final boolean nothingCalled = calls.isEmpty();
            Assertions.assertTrue(nothingCalled);
        }

        @Test
        public void aSingleCandidateIsEvaluatedThreeTimes() {
            // given
            final TypedEObject input = inputs.get(0);

            // when
            final Evaluation evaluation = evaluator.evaluate(input);

            // then
            final int numberOfSamples = evaluation.samples()
                                                  .size();
            final Object y = evaluation.output()
                                       .eGet(ObjectiveSamplesTest.Y);

            Assertions.assertEquals(3, numberOfSamples);
            Assertions.assertEquals(1.0, y);
            Mockito.verify(evaluationService, Mockito.never()).evaluate(Mockito.any());
        }

        @Test
        public void everyCandidateIsEvaluatedThreeTimesInARowAndAggregated() {
            // when
            final BatchEvaluation batch = evaluator.evaluateAll(inputs);

            // then
            final TypedEObject first = inputs.get(0);
            final TypedEObject secondInput = inputs.get(1);
            final TypedEObject third = inputs.get(2);
            final List<TypedEObject> expectedCalls = List.of(first, first, first,
                                                             secondInput, secondInput, secondInput,
                                                             third, third, third);
            Assertions.assertEquals(expectedCalls, calls);

            final Evaluation second = batch.evaluations()
                                           .get(1);
            final TypedEObject output = second.output();
            final List<Double> expectedSamples = List.of(3.0, 4.0, 5.0);
            final List<TypedEObject> samples = second.samples()
                                                     .samples();
            final List<Object> sampleValues = values(samples);
            final Object y = output.eGet(ObjectiveSamplesTest.Y);
            final Object z = output.eGet(ObjectiveSamplesTest.Z);

            Assertions.assertEquals(expectedSamples, sampleValues);
            Assertions.assertEquals(4.0, y);
            Assertions.assertEquals(40.0, z);
            Mockito.verify(comparator).toValue(Mockito.same(output), Mockito.any(), Mockito.any());
        }
    }

    @Nested
    @DisplayName("given re-evaluation with 1 sample of a new candidate")
    class ReEvaluationWithOneSample {
        private final Evaluator evaluator = evaluatorWith(new ReEvaluation(1, SampleAggregation.MEAN));

        @Test
        public void aCutOffBudgetReEvaluatesTheCandidatesItCovers() {
            // given
            final List<Evaluation> previous = evaluator.evaluateAll(inputs)
                                                       .evaluations();
            remaining = OptionalLong.of(2);

            // when
            final BatchEvaluation batch = evaluator.reEvaluateAll(inputs, previous);

            // then
            final int numberOfEvaluations = batch.evaluations()
                                                 .size();
            final boolean exhausted = batch.isExhausted();
            final int numberOfCalls = calls.size();

            Assertions.assertEquals(2, numberOfEvaluations);
            Assertions.assertTrue(exhausted);
            Assertions.assertEquals(5, numberOfCalls);
        }

        @Test
        public void aNewCandidateHasOneRecordedSample() {
            // given
            final TypedEObject input = inputs.get(0);

            // when
            final Evaluation evaluation = evaluator.evaluate(input);

            // then
            final ObjectiveSamples samples = evaluation.samples();
            final int numberOfSamples = samples.size();
            final Object recordedNumber = samples.toProperties()
                                                 .get(ObjectiveSamples.SAMPLES);

            Assertions.assertEquals(1, numberOfSamples);
            Assertions.assertEquals(1L, recordedNumber);
        }

        @Test
        public void aReEvaluationAddsOneSampleAndAggregatesAllSamples() {
            // given
            final List<TypedEObject> firstTwo = inputs.subList(0, 2);
            final List<Evaluation> previous = evaluator.evaluateAll(firstTwo)
                                                       .evaluations();

            // when
            final BatchEvaluation batch = evaluator.reEvaluateAll(firstTwo, previous);

            // then
            final List<Evaluation> evaluations = batch.evaluations();

            final Evaluation first = evaluations.get(0);
            final List<Double> expectedFirstSamples = List.of(0.0, 2.0);
            final List<TypedEObject> firstSamples = first.samples()
                                                         .samples();
            final List<Object> firstValues = values(firstSamples);
            final Object firstY = first.output()
                                       .eGet(ObjectiveSamplesTest.Y);
            Assertions.assertEquals(expectedFirstSamples, firstValues);
            Assertions.assertEquals(1.0, firstY);

            final Evaluation second = evaluations.get(1);
            final List<Double> expectedSecondSamples = List.of(1.0, 3.0);
            final List<TypedEObject> secondSamples = second.samples()
                                                           .samples();
            final List<Object> secondValues = values(secondSamples);
            final Object secondY = second.output()
                                         .eGet(ObjectiveSamplesTest.Y);
            Assertions.assertEquals(expectedSecondSamples, secondValues);
            Assertions.assertEquals(2.0, secondY);
        }
    }

    @Nested
    @DisplayName("given resampling with 3 samples and the best candidate so far by a confidence bound of weight 2")
    class ConfidenceBound {
        /**
         * The samples of the first candidate are y = 0, 1, 2 (mean 1, s = 1) and z = 0, 10, 20
         *   (mean 10, s = 10), y is minimised and z maximised.
         */
        private final Goals goals = new Goals(List.of(new Goal.Minimise(ObjectiveSamplesTest.Y),
                                                      new Goal.Maximise(ObjectiveSamplesTest.Z)));

        private final double standardErrorFactor = 2.0 / Math.sqrt(3.0);

        @Test
        public void aCandidateWithOneSampleGetsNoBound() {
            // given
            final List<FitnessStep> noSteps = List.of();
            final FitnessPipeline boundedPipeline = new FitnessPipeline(goals, noSteps);
            final Evaluator evaluator = new Evaluator(evaluationService, boundedPipeline, comparator,
                                                      new ReEvaluation(1, SampleAggregation.MEAN,
                                                                       new BestConfidenceBound(2.0, 2)));
            final TypedEObject input = inputs.get(0);

            // when
            final Evaluation first = evaluator.evaluate(input);
            final List<TypedEObject> reEvaluated = List.of(input);
            final List<Evaluation> previous = List.of(first);
            final BatchEvaluation second = evaluator.reEvaluateAll(reEvaluated, previous);

            // then
            final FitnessBound firstBound = first.bound();
            final FitnessBound secondBound = second.evaluations()
                                                   .getFirst()
                                                   .bound();

            Assertions.assertNull(firstBound);
            Assertions.assertNotNull(secondBound);
        }

        @Test
        public void aRuleWithoutABoundGetsNoBound() {
            // given
            final List<FitnessStep> noSteps = List.of();
            final BestSoFarRule rule = new BestCurrentEstimate(1);

            // when
            final Evaluation evaluation = evaluateFirstCandidate(noSteps, rule);

            // then
            final FitnessBound bound = evaluation.bound();

            Assertions.assertNull(bound);
        }

        private Evaluation evaluateFirstCandidate(final List<FitnessStep> steps, final BestSoFarRule rule) {
            final FitnessPipeline boundedPipeline = new FitnessPipeline(goals, steps);
            final Evaluator evaluator = new Evaluator(evaluationService, boundedPipeline, comparator,
                                                      new Resampling(3, SampleAggregation.MEAN, rule));
            final TypedEObject input = inputs.get(0);

            return evaluator.evaluate(input);
        }

        @Test
        public void everyComponentOfTheCanonicalFitnessGetsWeightTimesItsStandardError() {
            // given
            final List<FitnessStep> noSteps = List.of();
            final BestSoFarRule rule = new BestConfidenceBound(2.0, 2);

            // when
            final Evaluation evaluation = evaluateFirstCandidate(noSteps, rule);

            // then: the canonical fitness is (1, -10)
            final Fitness boundFitness = evaluation.bound()
                                                   .fitness();
            final double[] bound = boundFitness.values();
            final double[] fitness = evaluation.fitness()
                                               .values();
            final TypedEObject output = evaluation.output();

            Assertions.assertArrayEquals(new double[] {1.0, -10.0}, fitness, 1.0e-12);
            Assertions.assertArrayEquals(new double[] {1.0 + standardErrorFactor, -10.0 + 10.0 * standardErrorFactor},
                                         bound, 1.0e-12);
            Mockito.verify(comparator).toValue(Mockito.same(output),
                                               Mockito.eq(boundFitness),
                                               Mockito.any());
        }

        @Test
        public void theBoundIsRecordedForEveryComponent() {
            // given
            final List<FitnessStep> noSteps = List.of();
            final BestSoFarRule rule = new BestConfidenceBound(2.0, 2);

            // when
            final Evaluation evaluation = evaluateFirstCandidate(noSteps, rule);

            // then
            final List<Double> expected = List.of(1.0 + standardErrorFactor, -10.0 + 10.0 * standardErrorFactor);
            final Map<String, Object> expectedProperties = Map.of(FitnessBound.FITNESS_BOUND, expected);
            final Map<String, Object> properties = evaluation.bound()
                                                             .toProperties();

            Assertions.assertEquals(expectedProperties, properties);
        }

        @Test
        public void theBoundOfAWeightedSumIsTheStandardErrorOfTheSum() {
            // given: the fitness of a sample is y - z = -9 n, so s = 9
            final Map<String, Double> weights = Map.of("y", 1.0, "z", 1.0);
            final FitnessStep weightedSum = new WeightedSumStep(weights, false);
            final List<FitnessStep> steps = List.of(weightedSum);
            final BestSoFarRule rule = new BestConfidenceBound(2.0, 2);

            // when
            final Evaluation evaluation = evaluateFirstCandidate(steps, rule);

            // then
            final double[] fitness = evaluation.fitness()
                                               .values();
            final double[] bound = evaluation.bound()
                                             .fitness()
                                             .values();

            Assertions.assertArrayEquals(new double[] {-9.0}, fitness, 1.0e-12);
            Assertions.assertArrayEquals(new double[] {-9.0 + 9.0 * standardErrorFactor}, bound, 1.0e-12);
        }
    }
}
