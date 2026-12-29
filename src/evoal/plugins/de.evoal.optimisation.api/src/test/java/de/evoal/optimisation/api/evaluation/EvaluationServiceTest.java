package de.evoal.optimisation.api.evaluation;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.enterprise.inject.Instance;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentMatchers;
import org.mockito.MockSettings;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import de.evoal.core.api.random.EvaluationTask;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.cdi.OptimisationComponentProducer;
import de.evoal.optimisation.api.events.IndividualEvaluated;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.events.RunListener;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.execution.MetricContributor;
import de.evoal.optimisation.api.run.RunTimes;
import de.evoal.optimisation.api.run.RunTimesFixtures;

/**
 * The evaluation service ({@link EvaluationService}): counting the evaluations per source, the budgets with their
 *   exhaustion policies, the metrics of the counters and budgets, and the evaluation of batches on several threads.
 */
public class EvaluationServiceTest {
    private final TypedEObject candidate = Mockito.mock(TypedEObject.class);

    private final OptimisationComponentProducer componentProducer = Mockito.mock(OptimisationComponentProducer.class);

    private Execution execution;

    private OptimisationFunction function;

    private final RunListener listener = Mockito.mock(RunListener.class);

    private final TypedEObject output = Mockito.mock(TypedEObject.class);

    private RandomService randomService;

    private final ExecutionRecorder recorder = new ExecutionRecorder();

    private final EvaluationService service = new EvaluationService();

    /**
     * The times of a run whose clock stands still at 1970-01-01T00:00:00Z, since the service does not publish the
     *   start of the run.
     */
    private final RunTimes times = RunTimesFixtures.fixedTimes(0L);

    private final RunEventDispatcher events = new RunEventDispatcher(recorder, times);

    /**
     * Adds the candidate of the event {@link IndividualEvaluated} that the listener received.
     */
    private static boolean addCandidate(final List<TypedEObject> published, final InvocationOnMock invocation) {
        final IndividualEvaluated event = invocation.getArgument(0);
        final TypedEObject evaluated = event.candidate();

        return published.add(evaluated);
    }

    /**
     * @return {@code n} distinct candidates.
     */
    private static List<TypedEObject> candidates(final int n) {
        final List<TypedEObject> candidates = new ArrayList<>();
        for(int i = 0; i < n; ++i) {
            final TypedEObject candidate = Mockito.mock(TypedEObject.class, "candidate-" + i);
            candidates.add(candidate);
        }

        return candidates;
    }

    /**
     * @return Whether the definition is the one of the metric {@value EvaluationService#INTERRUPTED_METRIC}.
     */
    private static boolean definesInterruption(final MetricDefinition definition) {
        final String name = definition.getName();

        return EvaluationService.INTERRUPTED_METRIC.equals(name);
    }

    /**
     * @return The metric definition of the given name.
     */
    private MetricDefinition definitionNamed(final String name) {
        return execution.getMetricDefinitions()
                        .stream()
                        .filter(definition -> definition.getName().equals(name))
                        .findFirst()
                        .orElseThrow();
    }

    private void evaluateTimes(final int numberOfEvaluations) {
        for(int i = 0; i < numberOfEvaluations; ++i) {
            service.evaluate(candidate);
        }
    }

    /**
     * @return The execution metric of the given name.
     */
    private Number executionMetric(final String name) {
        return execution.getMetrics()
                        .get(name);
    }

    /**
     * @return A function that reports the given evaluation sources.
     */
    private static OptimisationFunction functionWithSources(final Set<EvaluationSource> sources) {
        final MockSettings settings = Mockito.withSettings()
                                             .extraInterfaces(EvaluationSourceProvider.class);
        final OptimisationFunction function = Mockito.mock(OptimisationFunction.class, settings);
        Mockito.when(((EvaluationSourceProvider) function).getEvaluationSources())
               .thenReturn(sources);

        return function;
    }

    @BeforeEach
    public void injectDependencies() throws Exception {
        final RandomService seeded = RandomService.withSeed(42);
        randomService = Mockito.spy(seeded);

        final Field producerField = EvaluationService.class.getDeclaredField("componentProducer");
        producerField.setAccessible(true);
        producerField.set(service, componentProducer);

        final Field eventsField = EvaluationService.class.getDeclaredField("events");
        eventsField.setAccessible(true);
        eventsField.set(service, events);
        final List<RunListener> listeners = List.of(listener);
        events.dispatchTo(listeners);

        final Field randomField = EvaluationService.class.getDeclaredField("randomService");
        randomField.setAccessible(true);
        randomField.set(service, randomService);

        final Field recorderField = EvaluationService.class.getDeclaredField("recorder");
        recorderField.setAccessible(true);
        recorderField.set(service, recorder);

        useThreads(1);

        // the recorder lets the service define its counters
        @SuppressWarnings("unchecked")
        final Instance<MetricContributor> contributors = Mockito.mock(Instance.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doAnswer(invocation -> List.<MetricContributor>of(service).iterator())
               .when(contributors)
               .iterator();

        final Field contributorsField = ExecutionRecorder.class.getDeclaredField("contributors");
        contributorsField.setAccessible(true);
        contributorsField.set(recorder, contributors);

        final Field protocolField = ExecutionRecorder.class.getDeclaredField("reproducibility");
        protocolField.setAccessible(true);
        protocolField.set(recorder, new ReproducibilityProtocol());
    }

    /**
     * Makes the producer return the function and starts a run.
     */
    private void startRunWith(final OptimisationFunction function) {
        this.function = function;
        Mockito.when(componentProducer.create(OptimisationFunction.class,
                                              OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                                              "algorithm.optimisation-function"))
               .thenReturn(function);
        Mockito.when(function.evaluate(ArgumentMatchers.any())).thenReturn(output);

        recorder.defineContributions();
        execution = recorder.getExecution();
    }

    /**
     * Makes the producer return the function without stubbing it and starts a run.
     */
    private void startRunWithFunction(final OptimisationFunction function) {
        this.function = function;
        Mockito.when(componentProducer.create(OptimisationFunction.class,
                                              OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                                              "algorithm.optimisation-function"))
               .thenReturn(function);

        recorder.defineContributions();
        execution = recorder.getExecution();
    }

    /**
     * Makes the producer return a mocked function and starts a run.
     */
    private void startRunWithMockedFunction() {
        final OptimisationFunction mocked = Mockito.mock(OptimisationFunction.class);
        startRunWith(mocked);
    }

    /**
     * Gives the service an executor with the number of threads.
     */
    private EvaluationExecutor useThreads(final int threads) throws Exception {
        final EvaluationExecutor executor = EvaluationExecutor.withThreads(threads);

        final Field executorField = EvaluationService.class.getDeclaredField("executor");
        executorField.setAccessible(true);
        executorField.set(service, executor);

        return executor;
    }

    /**
     * A function that needs a random time per evaluation, returns one output per candidate
     *   and records the task context and the concurrency of its calls.
     */
    private static class RecordingFunction extends OptimisationFunctionImpl {
        /**
         * The candidates whose evaluation fails.
         */
        private final List<TypedEObject> failing = new ArrayList<>();

        private final AtomicInteger inFlight = new AtomicInteger();

        private final AtomicInteger maximumInFlight = new AtomicInteger();

        private final Map<TypedEObject, TypedEObject> outputs = new IdentityHashMap<>();

        private final Map<TypedEObject, EvaluationTask> tasks = new ConcurrentHashMap<>();

        private final Map<TypedEObject, String> threads = new ConcurrentHashMap<>();

        private final boolean threadSafe;

        RecordingFunction(final boolean threadSafe, final List<TypedEObject> candidates) {
            this.threadSafe = threadSafe;

            for(final TypedEObject candidate : candidates) {
                final TypedEObject output = Mockito.mock(TypedEObject.class);
                outputs.put(candidate, output);
            }
        }

        @Override
        public TypedEObject evaluate(final TypedEObject candidate) {
            final int current = inFlight.incrementAndGet();
            maximumInFlight.accumulateAndGet(current, Math::max);

            try {
                final EvaluationTask task = EvaluationTask.current()
                                                          .orElseThrow();
                final String threadName = Thread.currentThread()
                                                .getName();
                final int delay = ThreadLocalRandom.current()
                                                   .nextInt(3);
                tasks.put(candidate, task);
                threads.put(candidate, threadName);
                Thread.sleep(delay);

                if(failing.contains(candidate)) {
                    final String name = ((Object) candidate).toString();
                    throw new IllegalArgumentException(name);
                }

                return outputs.get(candidate);
            } catch(final InterruptedException e) {
                throw new IllegalStateException(e);
            } finally {
                inFlight.decrementAndGet();
            }
        }

        @Override
        public boolean isThreadSafe() {
            return threadSafe;
        }
    }

    @Nested
    @DisplayName("given a real optimisation function")
    class RealFunction {
        @Test
        public void bindsTheTaskOfEachEvaluation() {
            // given
            final List<EvaluationTask> tasks = new ArrayList<>();
            Mockito.when(function.evaluate(ArgumentMatchers.any())).thenAnswer(invocation -> recordTask(tasks));
            Mockito.doReturn(3L).when(randomService).getRun();

            // when
            evaluateTimes(2);

            // then
            final List<EvaluationTask> expected = List.of(new EvaluationTask(3, 0), new EvaluationTask(3, 1));
            final boolean noTaskAfterwards = EvaluationTask.current()
                                                           .isEmpty();
            Assertions.assertEquals(expected, tasks);
            Assertions.assertTrue(noTaskAfterwards);
        }

        @Test
        public void countsAFailedEvaluation() {
            // given
            Mockito.when(function.evaluate(candidate)).thenThrow(new IllegalStateException("simulation failed"));

            // when
            Assertions.assertThrows(IllegalStateException.class, () -> service.evaluate(candidate));

            // then
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            Assertions.assertEquals(1, real);
        }

        @Test
        public void countsEveryEvaluationAsReal() {
            // when
            evaluateTimes(3);

            // then
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final long surrogate = service.numberOfEvaluations(EvaluationSource.SURROGATE);
            Assertions.assertEquals(3, real);
            Assertions.assertEquals(0, surrogate);
        }

        @Test
        public void createsTheFunctionOnce() {
            // when
            evaluateTimes(2);

            // then
            Mockito.verify(componentProducer, Mockito.times(1))
                   .create(OptimisationFunction.class,
                           OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                           "algorithm.optimisation-function");
        }

        @Test
        public void definesACounterMetricPerSource() {
            // when
            final List<MetricDefinition> definitions = execution.getMetricDefinitions();

            // then
            final int numberOfDefinitions = definitions.size();
            Assertions.assertEquals(2, numberOfDefinitions);

            for(final EvaluationSource source : EvaluationSource.values()) {
                final String metricName = source.getMetricName();
                final MetricDefinition definition = definitionNamed(metricName);
                final MetricKind kind = definition.getKind();
                final MetricScope scope = definition.getScope();

                Assertions.assertEquals(MetricKind.COUNTER, kind);
                Assertions.assertEquals(MetricScope.ITERATION, scope);
            }
        }

        @Test
        public void doesNotPublishAFailedEvaluation() {
            // given
            Mockito.when(function.evaluate(candidate)).thenThrow(new IllegalStateException("simulation failed"));

            // when
            Assertions.assertThrows(IllegalStateException.class, () -> service.evaluate(candidate));

            // then
            Mockito.verifyNoInteractions(listener);
        }

        @Test
        public void publishesTheEvaluation() {
            // when
            service.evaluate(candidate);

            // then
            final Set<EvaluationSource> sources = Set.of(EvaluationSource.REAL);
            final IndividualEvaluated expected = new IndividualEvaluated(candidate, output, sources);
            Mockito.verify(listener).on(expected);
        }

        /**
         * Notes the task of the current evaluation and returns the output.
         */
        private TypedEObject recordTask(final List<EvaluationTask> tasks) {
            final EvaluationTask task = EvaluationTask.current()
                                                      .orElseThrow();
            tasks.add(task);

            return output;
        }

        @Test
        public void returnsTheResultOfTheFunction() {
            // when
            final TypedEObject result = service.evaluate(candidate);

            // then
            Assertions.assertSame(output, result);
        }

        @BeforeEach
        public void startRun() {
            startRunWithMockedFunction();
        }

        @Test
        public void writesTheCountersIntoTheIteration() {
            // given
            evaluateTimes(2);
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            service.contributeTo(iteration);

            // then
            final Number real = iteration.getMetrics()
                                         .get("evaluations.real");
            final Number surrogate = iteration.getMetrics()
                                              .get("evaluations.surrogate");
            Assertions.assertEquals(2L, real);
            Assertions.assertEquals(0L, surrogate);
        }
    }

    @Nested
    @DisplayName("given a surrogate function")
    class SurrogateFunction {
        @Test
        public void countsEveryEvaluationAsSurrogate() {
            // when
            evaluateTimes(3);

            // then
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final long surrogate = service.numberOfEvaluations(EvaluationSource.SURROGATE);
            Assertions.assertEquals(0, real);
            Assertions.assertEquals(3, surrogate);
        }

        @Test
        public void doesNotUseABudgetOfRealEvaluations() {
            // given
            service.limit(EvaluationSource.REAL, 1, ExhaustionPolicy.CUT_OFF);

            // when
            evaluateTimes(3);

            // then
            final long surrogate = service.numberOfEvaluations(EvaluationSource.SURROGATE);
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.empty();
            Assertions.assertEquals(3, surrogate);
            Assertions.assertEquals(expectedRemaining, remaining);
        }

        @BeforeEach
        public void startRun() {
            final Set<EvaluationSource> sources = Set.of(EvaluationSource.SURROGATE);
            final OptimisationFunction surrogate = functionWithSources(sources);

            startRunWith(surrogate);
        }

        @Test
        public void usesABudgetOfAllEvaluations() {
            // given
            service.limit(EvaluationCount.ALL, 2, ExhaustionPolicy.CUT_OFF);
            evaluateTimes(2);

            // when
            final EvaluationBudgetExhaustedException exception =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class,
                                            () -> service.evaluate(candidate));

            // then
            final EvaluationCount counted = exception.getCounted();
            final long all = service.numberOfEvaluations(EvaluationCount.ALL);
            final Number budget = executionMetric("evaluations.all.budget");
            Assertions.assertEquals(EvaluationCount.ALL, counted);
            Assertions.assertEquals(2, all);
            Assertions.assertEquals(2L, budget);
        }

        @Test
        public void usesABudgetOfSurrogateEvaluations() {
            // given
            service.limit(EvaluationCount.SURROGATE, 2, ExhaustionPolicy.CUT_OFF);
            evaluateTimes(2);

            // when
            final EvaluationBudgetExhaustedException exception =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class,
                                            () -> service.evaluate(candidate));

            // then
            final EvaluationCount counted = exception.getCounted();
            final long surrogate = service.numberOfEvaluations(EvaluationSource.SURROGATE);
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.of(0);
            final Number budget = executionMetric("evaluations.surrogate.budget");
            Assertions.assertEquals(EvaluationCount.SURROGATE, counted);
            Assertions.assertEquals(2, surrogate);
            Assertions.assertEquals(expectedRemaining, remaining);
            Assertions.assertEquals(2L, budget);
        }
    }

    @Nested
    @DisplayName("given cut-off budgets of the real and of all evaluations")
    class SeveralBudgets {
        @Test
        public void aBudgetOfAllEvaluationsDoesNotChangeTheRealBudget() {
            // given
            service.limit(EvaluationCount.ALL, 3, ExhaustionPolicy.CUT_OFF);

            // when
            final Executable limiting = () -> service.limit(EvaluationCount.REAL, 2, ExhaustionPolicy.CUT_OFF);

            // then
            Assertions.assertDoesNotThrow(limiting);

            final Number allBudget = executionMetric("evaluations.all.budget");
            final Number realBudget = executionMetric("evaluations.real.budget");
            Assertions.assertEquals(3L, allBudget);
            Assertions.assertEquals(2L, realBudget);
        }

        @BeforeEach
        public void startRun() {
            startRunWithMockedFunction();
        }

        @Test
        public void theSmallerBudgetOfAllEvaluationsStopsTheEvaluations() {
            // given
            service.limit(EvaluationCount.REAL, 5, ExhaustionPolicy.CUT_OFF);
            service.limit(EvaluationCount.ALL, 3, ExhaustionPolicy.CUT_OFF);

            // when
            evaluateTimes(3);

            // then
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.of(0);
            Assertions.assertEquals(expectedRemaining, remaining);

            final EvaluationBudgetExhaustedException exception =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class,
                                            () -> service.evaluate(candidate));
            final EvaluationCount counted = exception.getCounted();
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            Assertions.assertEquals(EvaluationCount.ALL, counted);
            Assertions.assertEquals(3, real);
        }

        @Test
        public void theSmallerRealBudgetStopsTheEvaluations() {
            // given
            service.limit(EvaluationCount.REAL, 2, ExhaustionPolicy.CUT_OFF);
            service.limit(EvaluationCount.ALL, 5, ExhaustionPolicy.CUT_OFF);

            // when
            evaluateTimes(1);

            // then
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.of(1);
            Assertions.assertEquals(expectedRemaining, remaining);

            service.evaluate(candidate);
            final EvaluationBudgetExhaustedException exception =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class,
                                            () -> service.evaluate(candidate));
            final EvaluationCount counted = exception.getCounted();
            Assertions.assertEquals(EvaluationCount.REAL, counted);
        }
    }

    @Nested
    @DisplayName("given a cut-off budget of 2 real evaluations")
    class CutOffBudget {
        @Test
        public void aDifferentLimitIsRejected() {
            // when
            final IllegalArgumentException exception =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> service.limit(EvaluationSource.REAL, 3, ExhaustionPolicy.CUT_OFF));

            // then
            final String message = exception.getMessage();
            final boolean namesTheBudgets = message.contains("'evaluations.real', budgets 2 and 3");
            Assertions.assertTrue(namesTheBudgets, message);
        }

        @Test
        public void aLimitIsRejectedAfterTheDefinitionPhase() {
            // given
            recorder.beginExecution();

            // when
            final Executable limiting = () -> service.limit(EvaluationSource.SURROGATE, 3, ExhaustionPolicy.CUT_OFF);

            // then
            Assertions.assertThrows(IllegalStateException.class, limiting);
        }

        @Test
        public void evaluatesUpToTheBudget() {
            // when
            evaluateTimes(2);

            // then
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            Assertions.assertEquals(2, real);
        }

        @Test
        public void recordsTheLimitAsExecutionMetric() {
            // when
            final MetricDefinition definition = definitionNamed("evaluations.real.budget");

            // then
            final MetricScope scope = definition.getScope();
            final String description = definition.getDescription();
            final String descriptionOfTheBudget = EvaluationCount.REAL.getBudgetDescription();
            final Number budget = executionMetric("evaluations.real.budget");
            Assertions.assertEquals(MetricScope.EXECUTION, scope);
            Assertions.assertEquals(descriptionOfTheBudget, description);
            Assertions.assertEquals(2L, budget);
        }

        @Test
        public void rejectsAnEvaluationBeyondTheBudget() {
            // given
            evaluateTimes(2);

            // when
            final EvaluationBudgetExhaustedException exception =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class,
                                            () -> service.evaluate(candidate));

            // then
            final EvaluationCount counted = exception.getCounted();
            final long budget = exception.getBudget();
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            Assertions.assertEquals(EvaluationCount.REAL, counted);
            Assertions.assertEquals(2, budget);
            Assertions.assertEquals(2, real);
            Mockito.verify(function, Mockito.times(2)).evaluate(candidate);
        }

        @BeforeEach
        public void startRun() {
            startRunWithMockedFunction();
            service.limit(EvaluationSource.REAL, 2, ExhaustionPolicy.CUT_OFF);
        }

        @Test
        public void theSameLimitIsRejectedASecondTime() {
            // when
            final IllegalArgumentException exception =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> service.limit(EvaluationSource.REAL, 2, ExhaustionPolicy.CUT_OFF));

            // then
            final String message = exception.getMessage();
            final boolean namesTheRule = message.contains("at most one 'evaluation-budget' per 'counted-evaluations'");
            Assertions.assertTrue(namesTheRule, message);
        }
    }

    @Nested
    @DisplayName("given the budget metrics that the termination criterion of the run defined before")
    class BudgetMetricsDefinedBefore {
        @Test
        public void aLimitIsRejectedAfterTheDefinitionPhase() {
            // given
            recorder.beginExecution();

            // when
            final Executable limiting = () -> service.limit(EvaluationCount.REAL, 2, ExhaustionPolicy.CUT_OFF);

            // then
            Assertions.assertThrows(IllegalStateException.class, limiting);
        }

        @Test
        public void aLimitRecordsItsValueInTheExistingDefinition() {
            // when
            service.limit(EvaluationCount.REAL, 2, ExhaustionPolicy.CUT_OFF);

            // then
            final String metricName = "evaluations.real.budget";
            final long numberOfDefinitions = execution.getMetricDefinitions()
                                                      .stream()
                                                      .map(MetricDefinition::getName)
                                                      .filter(metricName::equals)
                                                      .count();
            final Number budget = executionMetric(metricName);
            Assertions.assertEquals(1, numberOfDefinitions);
            Assertions.assertEquals(2L, budget);
        }

        @BeforeEach
        public void startRun() {
            startRunWithMockedFunction();
            for(final EvaluationCount counted : EvaluationCount.values()) {
                final MetricDefinition definition = counted.toBudgetDefinition();
                recorder.define(definition);
            }
        }
    }

    @Nested
    @DisplayName("given a finish-iteration budget of 2 real evaluations")
    class FinishIterationBudget {
        @Test
        public void evaluatesBeyondTheBudget() {
            // when
            evaluateTimes(3);

            // then
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            Assertions.assertEquals(3, real);
        }

        @BeforeEach
        public void startRun() {
            startRunWithMockedFunction();
            service.limit(EvaluationSource.REAL, 2, ExhaustionPolicy.FINISH_ITERATION);
        }
    }

    @Nested
    @DisplayName("given limits with and without the policy cut-off")
    class InterruptedMetric {
        @Test
        public void aCutOffBudgetDefinesTheIterationMetricInterrupted() {
            // when
            service.limit(EvaluationSource.REAL, 2, ExhaustionPolicy.CUT_OFF);

            // then
            final MetricDefinition definition = execution.getMetricDefinitions()
                                                         .stream()
                                                         .filter(EvaluationServiceTest::definesInterruption)
                                                         .findFirst()
                                                         .orElseThrow();
            final MetricScope scope = definition.getScope();
            Assertions.assertEquals(MetricScope.ITERATION, scope);
        }

        @Test
        public void aFinishIterationBudgetDoesNotDefineTheMetricInterrupted() {
            // when
            service.limit(EvaluationSource.REAL, 2, ExhaustionPolicy.FINISH_ITERATION);

            // then
            final boolean isUndefined = recorder.findDefinition(EvaluationService.INTERRUPTED_METRIC)
                                                .isEmpty();
            Assertions.assertTrue(isUndefined);
        }

        @BeforeEach
        public void startRun() {
            startRunWithMockedFunction();
        }

        @Test
        public void twoCutOffBudgetsDefineTheMetricInterruptedOnce() {
            // when
            service.limit(EvaluationCount.REAL, 2, ExhaustionPolicy.CUT_OFF);
            service.limit(EvaluationCount.ALL, 5, ExhaustionPolicy.CUT_OFF);

            // then
            final long numberOfDefinitions = execution.getMetricDefinitions()
                                                      .stream()
                                                      .filter(EvaluationServiceTest::definesInterruption)
                                                      .count();
            Assertions.assertEquals(1, numberOfDefinitions);
        }
    }

    @Nested
    @DisplayName("given a batch of candidates")
    class Batches {
        private final List<TypedEObject> batch = candidates(40);

        @Test
        public void evaluatesTheWholeBatchBeyondAFinishIterationBudget() throws Exception {
            // given
            useThreads(8);
            final RecordingFunction recording = new RecordingFunction(true, batch);
            startRunWithFunction(recording);
            service.limit(EvaluationSource.REAL, 1, ExhaustionPolicy.FINISH_ITERATION);

            // when
            service.evaluateAll(batch);

            // then
            final int batchSize = batch.size();
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.empty();
            Assertions.assertEquals(batchSize, real);
            Assertions.assertEquals(expectedRemaining, remaining);
        }

        @ParameterizedTest
        @ValueSource(ints = { 1, 8 })
        public void indicesCountersAndEventsDoNotDependOnTheThreads(final int threads) throws Exception {
            // given
            useThreads(threads);
            final RecordingFunction recording = new RecordingFunction(true, batch);
            startRunWithFunction(recording);
            final List<TypedEObject> published = new ArrayList<>();
            Mockito.doAnswer(invocation -> addCandidate(published, invocation))
                   .when(listener)
                   .on(ArgumentMatchers.any(IndividualEvaluated.class));

            // when
            service.evaluate(candidate);
            service.evaluateAll(batch);

            // then
            final int batchSize = batch.size();
            for(int i = 0; i < batchSize; ++i) {
                final TypedEObject member = batch.get(i);
                final EvaluationTask task = recording.tasks.get(member);

                Assertions.assertEquals(new EvaluationTask(0, i + 1), task);
            }

            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final int numberPublished = published.size();
            final List<TypedEObject> publishedOfBatch = published.subList(1, numberPublished);
            Assertions.assertEquals(batchSize + 1, real);
            Assertions.assertEquals(batch, publishedOfBatch);
        }

        @Test
        public void neverCallsAFunctionThatIsNotThreadSafeConcurrently() throws Exception {
            // given
            useThreads(8);
            final RecordingFunction recording = new RecordingFunction(false, batch);
            startRunWithFunction(recording);

            // when
            service.evaluateAll(batch);

            // then
            final int maximumInFlight = recording.maximumInFlight.get();
            final String callingThread = Thread.currentThread()
                                               .getName();
            final List<String> expectedThreads = List.of(callingThread);
            final List<String> usedThreads = recording.threads.values()
                                                              .stream()
                                                              .distinct()
                                                              .toList();
            Assertions.assertEquals(1, maximumInFlight);
            Assertions.assertEquals(expectedThreads, usedThreads);
        }

        @ParameterizedTest
        @ValueSource(ints = { 1, 8 })
        public void rejectsABatchThatExceedsACutOffBudget(final int threads) throws Exception {
            // given
            useThreads(threads);
            final RecordingFunction recording = new RecordingFunction(true, batch);
            startRunWithFunction(recording);
            final long budget = batch.size() - 1;
            service.limit(EvaluationSource.REAL, budget, ExhaustionPolicy.CUT_OFF);

            // when
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, () -> service.evaluateAll(batch));

            // then
            final boolean noTasks = recording.tasks.isEmpty();
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.of(budget);
            Assertions.assertTrue(noTasks);
            Assertions.assertEquals(0, real);
            Assertions.assertEquals(expectedRemaining, remaining);
        }

        @ParameterizedTest
        @ValueSource(ints = { 1, 8 })
        public void returnsTheOutputsInTheOrderOfTheCandidates(final int threads) throws Exception {
            // given
            useThreads(threads);
            final RecordingFunction recording = new RecordingFunction(true, batch);
            startRunWithFunction(recording);

            // when
            final List<TypedEObject> outputs = service.evaluateAll(batch);

            // then
            final List<TypedEObject> expected = batch.stream()
                                                     .map(recording.outputs::get)
                                                     .toList();
            Assertions.assertEquals(expected, outputs);
        }

        @Test
        public void theThreadsAreStoppedAtTheEndOfTheRun() throws Exception {
            // given
            final EvaluationExecutor executor = useThreads(8);
            startRunWithFunction(new RecordingFunction(true, batch));
            service.evaluateAll(batch);

            // when
            final boolean hadThreads = executor.hasThreads();
            executor.shutdown();

            // then
            final boolean hasThreads = executor.hasThreads();
            Assertions.assertTrue(hadThreads);
            Assertions.assertFalse(hasThreads);
        }

        @ParameterizedTest
        @ValueSource(ints = { 1, 8 })
        public void throwsTheFailureWithTheLowestIndexAfterAllEvaluations(final int threads) throws Exception {
            // given
            useThreads(threads);
            final RecordingFunction recording = new RecordingFunction(true, batch);
            final TypedEObject thirtiethMember = batch.get(30);
            final TypedEObject seventhMember = batch.get(7);
            recording.failing.add(thirtiethMember);
            recording.failing.add(seventhMember);
            startRunWithFunction(recording);

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> service.evaluateAll(batch));

            // then
            final String message = failure.getMessage();
            final Throwable suppressed = failure.getSuppressed()[0];
            final String suppressedMessage = suppressed.getMessage();
            final int batchSize = batch.size();
            final int numberOfTasks = recording.tasks.size();
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final int successful = batchSize - 2;
            Assertions.assertEquals("candidate-7", message);
            Assertions.assertEquals("candidate-30", suppressedMessage);
            Assertions.assertEquals(batchSize, numberOfTasks);
            Assertions.assertEquals(batchSize, real);
            Mockito.verify(listener, Mockito.times(successful)).on(ArgumentMatchers.any(IndividualEvaluated.class));
        }

        @Test
        public void usesSeveralThreadsForAThreadSafeFunction() throws Exception {
            // given
            useThreads(8);
            final RecordingFunction recording = new RecordingFunction(true, batch);
            startRunWithFunction(recording);

            // when
            service.evaluateAll(batch);

            // then
            final long numberOfThreads = recording.threads.values()
                                                          .stream()
                                                          .distinct()
                                                          .count();
            final boolean severalThreads = numberOfThreads > 1;
            Assertions.assertTrue(severalThreads);
        }
    }

    @Nested
    @DisplayName("given a function with a real and a surrogate source, e.g. a 'mixed-function'")
    class MixedSources {
        @Test
        public void aBudgetOfOneSourceCountsOncePerCall() {
            // given
            service.limit(EvaluationCount.SURROGATE, 2, ExhaustionPolicy.CUT_OFF);
            evaluateTimes(2);

            // when
            final Executable evaluation = () -> service.evaluate(candidate);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, evaluation);

            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            Assertions.assertEquals(2, real);
        }

        @Test
        public void aCallUsesTwoEvaluationsOfABudgetOfAllEvaluations() {
            // given
            service.limit(EvaluationCount.ALL, 5, ExhaustionPolicy.CUT_OFF);
            evaluateTimes(2);

            // when
            final EvaluationBudgetExhaustedException exception =
                    Assertions.assertThrows(EvaluationBudgetExhaustedException.class,
                                            () -> service.evaluate(candidate));

            // then: 4 of 5 are used, a third call would need 2 more
            final EvaluationCount counted = exception.getCounted();
            final long all = service.numberOfEvaluations(EvaluationCount.ALL);
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.of(0);
            Assertions.assertEquals(EvaluationCount.ALL, counted);
            Assertions.assertEquals(4, all);
            Assertions.assertEquals(expectedRemaining, remaining);
        }

        @Test
        public void everyCallCountsOnceForEverySource() {
            // when
            evaluateTimes(3);

            // then
            final long real = service.numberOfEvaluations(EvaluationSource.REAL);
            final long surrogate = service.numberOfEvaluations(EvaluationSource.SURROGATE);
            final long all = service.numberOfEvaluations(EvaluationCount.ALL);
            Assertions.assertEquals(3, real);
            Assertions.assertEquals(3, surrogate);
            Assertions.assertEquals(6, all);
        }

        @BeforeEach
        public void startRun() {
            final Set<EvaluationSource> sources = Set.of(EvaluationSource.REAL, EvaluationSource.SURROGATE);
            final OptimisationFunction mixed = functionWithSources(sources);

            startRunWith(mixed);
        }

        @Test
        public void theRemainingEvaluationsAreCalls() {
            // given
            service.limit(EvaluationCount.ALL, 9, ExhaustionPolicy.CUT_OFF);
            service.limit(EvaluationCount.REAL, 10, ExhaustionPolicy.CUT_OFF);

            // when
            evaluateTimes(1);

            // then: the budget on all allows (9 - 2) / 2 = 3 more calls, the one on real 9
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.of(3);
            Assertions.assertEquals(expectedRemaining, remaining);
        }
    }

    @Nested
    @DisplayName("given a function whose calls are not counted")
    class UncountedFunction {
        @Test
        public void noCallIsCountedAndNoBudgetIsUsed() {
            // given
            service.limit(EvaluationCount.ALL, 1, ExhaustionPolicy.CUT_OFF);

            // when
            evaluateTimes(3);

            // then
            final long all = service.numberOfEvaluations(EvaluationCount.ALL);
            final OptionalLong remaining = service.remainingEvaluations();
            final OptionalLong expectedRemaining = OptionalLong.empty();
            Assertions.assertEquals(0, all);
            Assertions.assertEquals(expectedRemaining, remaining);
        }

        @BeforeEach
        public void startRun() {
            final Set<EvaluationSource> sources = Set.of();
            final OptimisationFunction uncounted = functionWithSources(sources);

            startRunWith(uncounted);
        }
    }
}
