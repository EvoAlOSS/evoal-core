package de.evoal.optimisation.api.evaluation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.Callable;

import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;

import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.core.api.random.EvaluationTask;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.cdi.OptimisationComponentProducer;
import de.evoal.optimisation.api.events.IndividualEvaluated;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.execution.MetricContributor;

/**
 * Evaluates candidates with the configured optimisation function
 *   ({@code algorithm.optimisation-function}) and counts the evaluations per
 *   {@link EvaluationSource}. Every call counts, also one that fails, once for every source
 *   the function reports ({@link EvaluationSource#of}): a 'mixed-function' with a real and a
 *   surrogate part counts one real evaluation and one surrogate prediction per call. The
 *   counters are the metrics {@code evaluations.real} and {@code evaluations.surrogate} of each
 *   iteration.
 * <p>
 * The number of evaluations of a source, or of all sources together, can be limited
 *   ({@link #limit}), with at most one limit per {@link EvaluationCount}. The limit is the
 *   execution metric {@code evaluations.<source>.budget} ({@code evaluations.all.budget} for
 *   all sources). With the policy
 *   {@link ExhaustionPolicy#CUT_OFF}, the service throws an
 *   {@link EvaluationBudgetExhaustedException} instead of exceeding a limit, and the
 *   interrupted iteration has the metric {@value #INTERRUPTED_METRIC}. A call uses as
 *   many evaluations of a limit as the limit counts sources of the call, e.g. two of a limit
 *   on all sources for a call with a real and a surrogate source.
 * <p>
 * Every evaluation gets an index, assigned in call order across all sources and starting
 *   at 0 in every run. The service binds the {@link EvaluationTask} (run and index) around the
 *   call of the optimisation function, so that the function can draw its random numbers
 *   from {@link RandomService#taskRandom(String)}.
 *
 * <h2>Parallel evaluation</h2>
 * {@link #evaluateAll(List)} evaluates a batch of candidates in three parts:
 * <ol>
 *   <li><em>reserve</em> (calling thread, in input order): checks the budget for the whole
 *     batch and assigns the evaluation indices,</li>
 *   <li><em>compute</em>: calls the optimisation function in the task context of each
 *     index, on the threads of the {@link EvaluationExecutor} if the function is
 *     {@linkplain OptimisationFunction#isThreadSafe() thread-safe}, otherwise one after
 *     another on the calling thread. The calling thread is one of the threads of the
 *     executor and evaluates its share of the batch,</li>
 *   <li><em>complete</em> (calling thread, in index order, after all evaluations have
 *     ended): counts the evaluations and publishes the events.</li>
 * </ol>
 * Therefore, the indices, the counters and the order of the events do not depend on the
 *   number of threads. The fitness pipeline and the comparator are not part of the service
 *   and stay on the thread of the algorithm.
 * <p>
 * Every run has its own service, so the counters, the indices and the limits start anew in
 *   every run. The service itself is not thread-safe: only the thread of the algorithm calls
 *   it.
 */
@RunScoped
@Slf4j
public class EvaluationService implements MetricContributor {
    /**
     * The iteration metric that marks the iteration an exhausted budget with the policy
     *   {@link ExhaustionPolicy#CUT_OFF} interrupted, with the value 1. It is defined with the
     *   first such limit ({@link #limit(EvaluationCount, long, ExhaustionPolicy)}), and the
     *   kernel records it ({@link de.evoal.optimisation.api.run.OptimisationRun}).
     */
    public static final String INTERRUPTED_METRIC = "interrupted";

    @Inject
    private OptimisationComponentProducer componentProducer;

    /**
     * The number of evaluations per source in the run.
     */
    private final Map<EvaluationSource, Long> counters = new EnumMap<>(EvaluationSource.class);

    /**
     * Publishes an {@link IndividualEvaluated} for every successful evaluation.
     */
    @Inject
    private RunEventDispatcher events;

    /**
     * The threads that compute the evaluations of a batch. Only used for batches of a
     *   thread-safe function.
     */
    @Inject
    private EvaluationExecutor executor;

    /**
     * The optimisation function of the run. It is created on first use in a run, so
     *   that applications whose algorithms do not use the service do not create it.
     */
    private OptimisationFunction function;

    /**
     * The limits of the run, by the evaluations they count.
     */
    private final Map<EvaluationCount, Limit> limits = new EnumMap<>(EvaluationCount.class);

    /**
     * The index of the next evaluation in the run.
     */
    private long nextIndex;

    /**
     * Whether the classes of the run have been prepared for parallel evaluations.
     */
    private boolean preparedForThreads;

    /**
     * Provides the run of the evaluation tasks.
     */
    @Inject
    private RandomService randomService;

    /**
     * The recorder of the run.
     */
    @Inject
    private ExecutionRecorder recorder;

    /**
     * Whether the current run has reported that its function is evaluated sequentially.
     */
    private boolean reportedSequentialEvaluation;

    /**
     * Counts the evaluations and publishes the successful ones in index order.
     *
     * @throws RuntimeException the failure with the lowest index, if any.
     */
    private List<TypedEObject> complete(final Set<EvaluationSource> sources,
                                        final List<TypedEObject> candidates,
                                        final List<Outcome> outcomes) {
        final long count = outcomes.size();
        for(final EvaluationSource source : sources) {
            counters.merge(source, count, Long::sum);
        }

        Throwable failure = null;
        final List<TypedEObject> outputs = new ArrayList<>(outcomes.size());
        for(int i = 0; i < outcomes.size(); ++i) {
            final Outcome outcome = outcomes.get(i);
            final Throwable outcomeFailure = outcome.failure();
            final TypedEObject output = outcome.output();

            if(outcomeFailure == null) {
                final TypedEObject candidate = candidates.get(i);
                events.publish(new IndividualEvaluated(candidate, output, sources));
            } else if(failure == null) {
                failure = outcomeFailure;
            } else {
                failure.addSuppressed(outcomeFailure);
            }
            outputs.add(output);
        }

        if(failure instanceof RuntimeException exception) {
            throw exception;
        }
        if(failure instanceof Error error) {
            throw error;
        }
        if(failure != null) {
            throw new IllegalStateException("The evaluation failed.", failure);
        }

        return outputs;
    }

    /**
     * Calls the optimisation function for every candidate and waits until all calls have
     *   ended.
     */
    private List<Outcome> compute(final OptimisationFunction currentFunction,
                                  final List<TypedEObject> candidates,
                                  final List<EvaluationTask> tasks) {
        if(candidates.size() <= 1 || !useThreads(currentFunction)) {
            final List<Outcome> outcomes = new ArrayList<>(candidates.size());
            for(int i = 0; i < candidates.size(); ++i) {
                final EvaluationTask task = tasks.get(i);
                final TypedEObject candidate = candidates.get(i);
                final Outcome outcome = Outcome.of(task, currentFunction, candidate);
                outcomes.add(outcome);
            }

            return outcomes;
        }

        final List<Outcome> outcomes = new ArrayList<>(candidates.size());
        int first = 0;
        if(!preparedForThreads) {
            // the first evaluation on this thread builds the caches of the classes it uses
            prepareClassesOf(candidates);
            final EvaluationTask firstTask = tasks.getFirst();
            final TypedEObject firstCandidate = candidates.getFirst();
            final Outcome firstOutcome = Outcome.of(firstTask, currentFunction, firstCandidate);
            outcomes.add(firstOutcome);
            first = 1;
            preparedForThreads = true;
        }

        final List<Callable<Outcome>> evaluations = new ArrayList<>(candidates.size() - first);
        for(int i = first; i < candidates.size(); ++i) {
            final EvaluationTask task = tasks.get(i);
            final TypedEObject candidate = candidates.get(i);

            evaluations.add(() -> Outcome.of(task, currentFunction, candidate));
        }
        final List<Outcome> parallelOutcomes = executor.invokeAll(evaluations);
        outcomes.addAll(parallelOutcomes);

        return outcomes;
    }

    /**
     * Defines the counters of the sources.
     */
    @Override
    public void contributeDefinitions(final ExecutionRecorder recorder) {
        for(final EvaluationSource source : EvaluationSource.values()) {
            final String metricName = source.getMetricName();
            final String description = source.getDescription();
            final MetricDefinition definition = toMetricDefinition(metricName,
                                                                   MetricKind.COUNTER,
                                                                   MetricScope.ITERATION,
                                                                   description);

            recorder.define(definition);
        }
    }

    @Override
    public void contributeTo(final Iteration iteration) {
        for(final EvaluationSource source : EvaluationSource.values()) {
            final long numberOfEvaluations = numberOfEvaluations(source);
            final String metricName = source.getMetricName();

            iteration.getMetrics()
                     .put(metricName, numberOfEvaluations);
        }
    }

    /**
     * @return How many evaluations of the counted ones a single call with the sources uses.
     */
    private static int countedPerCall(final EvaluationCount counted, final Set<EvaluationSource> sources) {
        return (int) sources.stream()
                            .filter(counted::includes)
                            .count();
    }

    /**
     * @return The optimisation function of the run.
     */
    private OptimisationFunction currentFunction() {
        if(function == null) {
            function = componentProducer.create(OptimisationFunction.class,
                                                OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                                                "algorithm.optimisation-function");
        }

        return function;
    }

    /**
     * Evaluates a candidate on the calling thread, counts the evaluation and publishes an
     *   {@link IndividualEvaluated} if the evaluation succeeds.
     *
     * @param candidate The candidate (a point of the search space).
     * @return The result of the optimisation function (a point of the optimisation space).
     * @throws EvaluationBudgetExhaustedException if the evaluation would exceed a limit with
     *   the policy {@link ExhaustionPolicy#CUT_OFF}.
     */
    public TypedEObject evaluate(final TypedEObject candidate) {
        final List<TypedEObject> batch = List.of(candidate);

        return evaluateAll(batch).getFirst();
    }

    /**
     * Evaluates a batch of candidates, in parallel if the optimisation function is
     *   thread-safe. All evaluations are counted, and for every successful evaluation an
     *   {@link IndividualEvaluated} is published in the order of the candidates.
     * <p>
     * The batch is evaluated completely or not at all: if a limit with the policy
     *   {@link ExhaustionPolicy#CUT_OFF} does not allow all evaluations, none is made. Callers
     *   that want to use the rest of the budget limit the batch to
     *   {@link #remainingEvaluations()}.
     *
     * @param candidates The candidates (points of the search space).
     * @return The results of the optimisation function, in the order of the candidates.
     * @throws EvaluationBudgetExhaustedException if the evaluations would exceed a limit with
     *   the policy {@link ExhaustionPolicy#CUT_OFF}.
     * @throws RuntimeException the failure of the evaluation with the lowest index, after all
     *   evaluations have ended. The failures of the other evaluations are suppressed
     *   exceptions of it.
     */
    public List<TypedEObject> evaluateAll(final List<TypedEObject> candidates) {
        final OptimisationFunction currentFunction = currentFunction();
        final Set<EvaluationSource> sources = EvaluationSource.of(currentFunction);

        final int numberOfCandidates = candidates.size();
        final List<EvaluationTask> tasks = reserve(sources, numberOfCandidates);
        final List<Outcome> outcomes = compute(currentFunction, candidates, tasks);

        return complete(sources, candidates, outcomes);
    }

    /**
     * Tells whether the batches of the run are computed on several threads: the run has more
     *   than one thread, and the optimisation function is
     *   {@linkplain OptimisationFunction#isThreadSafe() thread-safe}. It creates the
     *   optimisation function if it does not exist yet.
     *
     * @return {@code true} iff a batch of more than one candidate is evaluated in parallel.
     */
    public boolean evaluatesInParallel() {
        if(executor.threads() <= 1) {
            return false;
        }

        final OptimisationFunction currentFunction = currentFunction();

        return currentFunction.isThreadSafe();
    }

    /**
     * Limits the number of evaluations of a source in the run, see
     *   {@link #limit(EvaluationCount, long, ExhaustionPolicy)}.
     *
     * @param source The limited source.
     * @param maximum The maximum number of evaluations.
     * @param policy What happens if the limit is reached in the middle of an iteration.
     */
    public void limit(final EvaluationSource source, final long maximum, final ExhaustionPolicy policy) {
        final EvaluationCount counted = EvaluationCount.of(source);
        limit(counted, maximum, policy);
    }

    /**
     * Limits the number of the counted evaluations in the run. The limit is recorded as
     *   the execution metric {@link EvaluationCount#getBudgetMetricName()}, so it has to be
     *   set in the definition phase of the run (while the algorithm is created). The
     *   termination criterion of the run defines the budget metrics before it declares the
     *   budgets ({@link de.evoal.optimisation.api.cdi.TerminationCriterionProducer}), and the
     *   limit only records its value. Without that definition, e.g. in a test without the
     *   producer, the limit defines the metric itself
     *   ({@link EvaluationCount#toBudgetDefinition()}). The first limit with the policy
     *   {@link ExhaustionPolicy#CUT_OFF} also defines the iteration metric
     *   {@value #INTERRUPTED_METRIC}. The counted evaluations have at most one limit,
     *   also one with the same values is rejected. Limits of different counts apply together,
     *   e.g., one of the real evaluations and one of all evaluations. The termination criterion
     *   of the run sets the limits of its {@code 'evaluation-budget'} criteria
     *   ({@link BudgetDeclaring}).
     *
     * @param counted The limited evaluations.
     * @param maximum The maximum number of evaluations.
     * @param policy What happens if the limit is reached in the middle of an iteration.
     * @throws IllegalArgumentException if the counted evaluations already have a limit.
     * @throws IllegalStateException if the run is not in its definition phase.
     */
    public void limit(final EvaluationCount counted, final long maximum, final ExhaustionPolicy policy) {
        final Limit limit = new Limit(maximum, policy);
        final Limit existingLimit = limits.get(counted);
        final String countName = counted.getName();

        if(!recorder.isDefining()) {
            throw new IllegalStateException("Cannot limit '" + countName + "' to " + maximum
                                            + " after the definition phase of the run.");
        }

        if(existingLimit != null) {
            final long existingMaximum = existingLimit.maximum();

            throw new IllegalArgumentException("Two evaluation budgets count the same evaluations ('" + countName
                                               + "', budgets " + existingMaximum + " and " + maximum
                                               + "), a run allows at most one 'evaluation-budget' per "
                                               + "'counted-evaluations'.");
        }

        log.info("Limiting '{}' to {} ({}).", countName, maximum, policy);
        limits.put(counted, limit);

        final String metricName = counted.getBudgetMetricName();
        final boolean budgetIsDefined = recorder.findDefinition(metricName)
                                                .isPresent();
        if(!budgetIsDefined) {
            final MetricDefinition definition = counted.toBudgetDefinition();
            recorder.define(definition);
        }
        recorder.recordExecutionMetric(metricName, maximum);

        final boolean interruptsIterations = policy == ExhaustionPolicy.CUT_OFF;
        final boolean interruptionIsDefined = recorder.findDefinition(INTERRUPTED_METRIC)
                                                      .isPresent();
        if(interruptsIterations && !interruptionIsDefined) {
            final String interruptionDescription = "1 if an exhausted evaluation budget interrupted the iteration "
                                                   + "('cut-off'), missing otherwise.";
            final MetricDefinition interruption = toMetricDefinition(INTERRUPTED_METRIC,
                                                                     MetricKind.MEASURE,
                                                                     MetricScope.ITERATION,
                                                                     interruptionDescription);
            recorder.define(interruption);
        }
    }

    /**
     * @param source The source.
     * @return The number of evaluations of the source in the run.
     */
    public long numberOfEvaluations(final EvaluationSource source) {
        return counters.getOrDefault(source, 0L);
    }

    /**
     * @param counted The counted evaluations.
     * @return The number of the counted evaluations in the run.
     */
    public long numberOfEvaluations(final EvaluationCount counted) {
        return counted.count(this::numberOfEvaluations);
    }

    /**
     * The optimisation function of the run, e.g. for fitness steps that need the
     *   surrogate model the candidates are evaluated with. It is created on the first call
     *   in a run and shared with the evaluations.
     *
     * @return The optimisation function of the run.
     */
    public OptimisationFunction optimisationFunction() {
        return currentFunction();
    }

    /**
     * Prepares the classes of the candidates for the use by several threads.
     */
    private static void prepareClassesOf(final List<TypedEObject> candidates) {
        final Set<EClass> classes = Collections.newSetFromMap(new IdentityHashMap<>());
        for(final TypedEObject candidate : candidates) {
            final EClass eClass = candidate.eClass();

            if(eClass != null && classes.add(eClass)) {
                ConcurrentEClassAccess.prepare(eClass);
            }
        }
    }

    /**
     * The number of calls of the current optimisation function that the budget still allows
     *   before {@link #evaluateAll(List)} throws an {@link EvaluationBudgetExhaustedException}.
     *   A call with several counted sources uses several evaluations of a limit, e.g. two of a
     *   limit on all sources for a 'mixed-function' with a real and a surrogate part.
     *
     * @return The remaining calls, the smallest of the limits with the policy
     *   {@link ExhaustionPolicy#CUT_OFF} that count a source of the current function (their
     *   rest divided by the evaluations per call), or empty if there is no such limit.
     */
    public OptionalLong remainingEvaluations() {
        final OptimisationFunction currentFunction = currentFunction();
        final Set<EvaluationSource> sources = EvaluationSource.of(currentFunction);

        long remaining = Long.MAX_VALUE;
        boolean limited = false;
        for(final Map.Entry<EvaluationCount, Limit> entry : limits.entrySet()) {
            final EvaluationCount counted = entry.getKey();
            final Limit limit = entry.getValue();
            final int perCall = countedPerCall(counted, sources);
            if(limit.policy() != ExhaustionPolicy.CUT_OFF || perCall == 0) {
                continue;
            }

            limited = true;
            final long maximum = limit.maximum();
            final long used = numberOfEvaluations(counted);
            final long rest = Math.max(0, maximum - used);
            remaining = Math.min(remaining, rest / perCall);
        }

        return limited ? OptionalLong.of(remaining) : OptionalLong.empty();
    }

    /**
     * @throws EvaluationBudgetExhaustedException if a limit with the policy
     *   {@link ExhaustionPolicy#CUT_OFF} that counts a source of the calls does not allow the
     *   evaluations.
     */
    private void requireBudgetFor(final Set<EvaluationSource> sources, final int numberOfCandidates) {
        for(final Map.Entry<EvaluationCount, Limit> entry : limits.entrySet()) {
            final EvaluationCount counted = entry.getKey();
            final Limit limit = entry.getValue();
            final int perCall = countedPerCall(counted, sources);
            if(limit.policy() != ExhaustionPolicy.CUT_OFF || perCall == 0) {
                continue;
            }

            final long maximum = limit.maximum();
            if(numberOfEvaluations(counted) + (long) numberOfCandidates * perCall > maximum) {
                throw new EvaluationBudgetExhaustedException(counted, maximum);
            }
        }
    }

    /**
     * Checks the budget for the batch and assigns the evaluation indices.
     */
    private List<EvaluationTask> reserve(final Set<EvaluationSource> sources, final int numberOfCandidates) {
        requireBudgetFor(sources, numberOfCandidates);

        final long run = randomService.getRun();
        final List<EvaluationTask> tasks = new ArrayList<>(numberOfCandidates);
        for(int i = 0; i < numberOfCandidates; ++i) {
            tasks.add(new EvaluationTask(run, nextIndex++));
        }

        return tasks;
    }

    /**
     * @return The definition of an integer metric.
     */
    private static MetricDefinition toMetricDefinition(final String name,
                                                       final MetricKind kind,
                                                       final MetricScope scope,
                                                       final String description) {
        final MetricDefinition definition = MemoryFactory.eINSTANCE.createMetricDefinition();
        definition.setName(name);
        definition.setKind(kind);
        definition.setValueType(MetricValueType.INTEGER);
        definition.setScope(scope);
        definition.setDescription(description);

        return definition;
    }

    /**
     * Tells whether the batches of the function are computed on several threads
     *   ({@link #evaluatesInParallel()}) and logs once if the run has several threads but the
     *   function is not thread-safe.
     *
     * @return {@code true} iff the batches of the function are computed on several threads.
     */
    private boolean useThreads(final OptimisationFunction currentFunction) {
        if(evaluatesInParallel()) {
            return true;
        }

        final boolean severalThreads = executor.threads() > 1;
        if(severalThreads && !reportedSequentialEvaluation) {
            final String functionName = currentFunction.getClass()
                                                       .getSimpleName();
            log.info("The optimisation function {} is not declared thread-safe, evaluating its candidates one "
                     + "after another.", functionName);
            reportedSequentialEvaluation = true;
        }

        return false;
    }

    /**
     * A limit of the number of counted evaluations.
     *
     * @param maximum The maximum number of evaluations.
     * @param policy What happens if the limit is reached in the middle of an iteration.
     */
    private record Limit(long maximum, ExhaustionPolicy policy) {}

    /**
     * The result of one evaluation: either the output or the failure.
     */
    private record Outcome(TypedEObject output, Throwable failure) {
        /**
         * Calls the function in the task context of the evaluation.
         */
        static Outcome of(final EvaluationTask task,
                          final OptimisationFunction function,
                          final TypedEObject candidate) {
            try {
                final TypedEObject output = task.call(() -> function.evaluate(candidate));

                return new Outcome(output, null);
            } catch(final RuntimeException | Error e) {
                return new Outcome(null, e);
            }
        }
    }
}
