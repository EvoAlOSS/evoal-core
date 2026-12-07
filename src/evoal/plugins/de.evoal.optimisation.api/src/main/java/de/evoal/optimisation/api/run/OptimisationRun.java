package de.evoal.optimisation.api.run;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.cdi.Component;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.IndividualStub;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.events.IterationFinished;
import de.evoal.optimisation.api.events.IterationStarted;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.events.RunFinished;
import de.evoal.optimisation.api.events.RunListener;
import de.evoal.optimisation.api.events.RunStarted;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.model.IndividualIDGenerator;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriter;
import de.evoal.optimisation.api.statistics.writer.StatisticsWriterListener;

/**
 * Executes a run of an optimisation algorithm, the algorithm-specific part is a
 *   {@link SearchProcedure}:
 * <ol>
 *   <li>Iteration 0 initialises the search ({@link SearchProcedure#initialise(RunEventDispatcher)}).</li>
 *   <li>As long as the search can continue ({@link Progress#CONTINUE}), the budget is not
 *     exhausted, and the termination criterion agrees, the next iteration is executed
 *     ({@link SearchProcedure#iterate(int)}).</li>
 * </ol>
 * After every iteration, including one interrupted by an exhausted evaluation budget, the
 *   kernel creates the memory state of the iteration from the
 *   {@link SearchProcedure#population()} and publishes it: every executed step holds its
 *   outputs as individuals, related to their direct predecessors, and the ranks hold the
 *   members, related to the individuals of the previous iteration by their {@link Lineage}
 *   ({@link IterationRecording}). The individuals get their ids in the order of their first
 *   occurrence. A predecessor that is not a member of the previous iteration, but an unchanged
 *   copy of one ({@link Lineage.Kind#IDENTITY}), stands for its original.
 *   The properties of a candidate and of its lineage become the properties of the individual
 *   and of its relationship; they have to be defined in the {@link ExecutionRecorder}.
 *   The rule of the evaluation strategy chooses the best individual so far
 *   ({@link BestSoFarRule}, {@link BestSoFarTracker}): by default the first member whose
 *   optimisation value is better than the values of all earlier ones.
 * <p>
 * An iteration that an exhausted evaluation budget interrupted keeps the population as it
 *   was, and its ranks hold these members. The candidates that its steps evaluated before the
 *   budget ran out compete for the best individual so far as well
 *   ({@link BestSoFarTracker#updateInterrupted}), and the iteration has the metric
 *   {@value EvaluationService#INTERRUPTED_METRIC} with the value 1.
 * <p>
 * The run happens in the {@link de.evoal.core.api.cdi.RunScoped} scope that the
 *   {@link SearchRunner} opened, and the configured statistics writers receive the events of
 *   the run.
 */
@Dependent
@Slf4j
public class OptimisationRun {
    /**
     * Publishes the events of the run.
     */
    private final RunEventDispatcher events;

    /**
     * Creates the ids of the individuals.
     */
    private final IndividualIDGenerator idGenerator;

    /**
     * Provides the execution of the run.
     */
    private final ExecutionRecorder recorder;

    /**
     * The configured statistics writers.
     */
    private final StatisticsWriter statistics;

    /**
     * Chooses the best individual so far of the current run.
     */
    private BestSoFarTracker bestSoFar;

    /**
     * Provides the rule that chooses the best individual so far.
     */
    private final Supplier<BestSoFarRule> bestSoFarRule;

    /**
     * The stubs of the members of the previous iteration. The relationships of the next
     *   iteration refer to them instead of the records, so a record never refers to an
     *   earlier record and the run keeps only the iterations it needs in memory. Influences
     *   may refer to stubs of any earlier iteration, which their candidates hold
     *   ({@link Candidate#recordAs}).
     */
    private Map<Candidate, Individual> previousIndividuals = new IdentityHashMap<>();

    /**
     * Identifies the current execution of the run: the stubs that candidates hold from an
     *   earlier execution are no targets of influences.
     */
    private Object execution = new Object();

    /**
     * Whether a listener of the run reads the steps of the iterations
     *   ({@link RunListener#readsSteps()}); otherwise the iterations have no steps.
     */
    private boolean withSteps;

    /**
     * @param events Publishes the events of the run.
     * @param idGenerator Creates the ids of the individuals.
     * @param recorder Provides the execution of the run.
     * @param statistics The configured statistics writers.
     * @param evaluationStrategy The evaluation strategy of the run, whose rule chooses the
     *   best individual so far; it is read when the run starts.
     */
    @Inject
    public OptimisationRun(final RunEventDispatcher events,
                           final IndividualIDGenerator idGenerator,
                           final ExecutionRecorder recorder,
                           final @Component StatisticsWriter statistics,
                           final ConfiguredEvaluationStrategy evaluationStrategy) {
        this(events, idGenerator, recorder, statistics, evaluationStrategy::bestSoFar);
    }

    /**
     * Creates a kernel with a given rule for the best individual so far, e.g., for tests.
     *
     * @param events Publishes the events of the run.
     * @param idGenerator Creates the ids of the individuals.
     * @param recorder Provides the execution of the run.
     * @param statistics The configured statistics writers.
     * @param bestSoFarRule The rule that chooses the best individual so far.
     */
    public OptimisationRun(final RunEventDispatcher events,
                           final IndividualIDGenerator idGenerator,
                           final ExecutionRecorder recorder,
                           final StatisticsWriter statistics,
                           final BestSoFarRule bestSoFarRule) {
        this(events, idGenerator, recorder, statistics, () -> bestSoFarRule);
    }

    private OptimisationRun(final RunEventDispatcher events,
                            final IndividualIDGenerator idGenerator,
                            final ExecutionRecorder recorder,
                            final StatisticsWriter statistics,
                            final Supplier<BestSoFarRule> bestSoFarRule) {
        this.events = events;
        this.idGenerator = idGenerator;
        this.recorder = recorder;
        this.statistics = statistics;
        this.bestSoFarRule = bestSoFarRule;
    }

    /**
     * Executes a run.
     *
     * @param criterion Decides after every iteration whether the run continues.
     * @param procedure The algorithm-specific part of the run.
     */
    public void execute(final TerminationCriterion criterion, final SearchProcedure procedure) {
        bestSoFar = new BestSoFarTracker(bestSoFarRule.get());
        previousIndividuals = new IdentityHashMap<>();
        execution = new Object();

        final List<RunListener> listeners = List.of(new StatisticsWriterListener(statistics));
        withSteps = listeners.stream().anyMatch(RunListener::readsSteps);

        events.dispatchTo(listeners);
        try {
            events.publish(new RunStarted(recorder.getExecution()));

            int number = 0;
            boolean withinBudget = true;
            Progress progress = Progress.CONTINUE;

            events.publish(new IterationStarted(number));
            try {
                procedure.initialise(events);
            } catch(final EvaluationBudgetExhaustedException e) {
                logExhaustedBudget(e, number);
                withinBudget = false;
            }
            final Population initialPopulation = procedure.population();
            Iteration iteration = finishIteration(number, initialPopulation, !withinBudget);

            while(withinBudget && progress == Progress.CONTINUE && criterion.shouldContinue(iteration)) {
                number += 1;

                events.publish(new IterationStarted(number));
                try {
                    progress = procedure.iterate(number);
                } catch(final EvaluationBudgetExhaustedException e) {
                    logExhaustedBudget(e, number);
                    withinBudget = false;
                }
                final Population population = procedure.population();
                iteration = finishIteration(number, population, !withinBudget);
            }

            final IndividualRecord bestIndividual = bestSoFar.best();
            if(bestIndividual != null) {
                log.info("Finished after iteration {}, best individual: {} -> {}.",
                         number, bestIndividual.getInput(), bestSoFar.bestValue());
            }

            events.publish(new RunFinished(recorder.getExecution()));
        } finally {
            events.stopDispatching();
        }
    }

    /**
     * Creates the memory state of an iteration and publishes it: the executed steps with their
     *   outputs, if a listener reads them, and the ranked members ({@link IterationRecording}).
     *   The individuals have the same ids with and without the steps.
     *
     * @param number The number of the iteration.
     * @param population The population after the iteration.
     * @param interrupted Whether an exhausted evaluation budget interrupted the iteration: then
     *   the evaluated outputs of its steps compete for the best individual so far as well, and
     *   the iteration gets the metric {@value EvaluationService#INTERRUPTED_METRIC}.
     * @return The memory state.
     */
    private Iteration finishIteration(final int number, final Population population, final boolean interrupted) {
        final IterationRecording recording = new IterationRecording(idGenerator, recorder, previousIndividuals,
                                                                    execution);

        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);
        if(withSteps) {
            iteration.getSteps().addAll(recording.toSteps(population.steps()));
        } else {
            recording.numberSteps(population.steps());
        }

        final List<IterationRecording.Occurrence> members = recording.occurrencesOf(population.members());
        iteration.getRanks().addAll(recording.toRanks(members, population.ranks()));

        final List<ExecutedStep> steps = population.steps();
        if(interrupted) {
            bestSoFar.updateInterrupted(recording, steps, members);
            iteration.getMetrics().put(EvaluationService.INTERRUPTED_METRIC, 1L);
        } else {
            bestSoFar.update(recording, steps, members);
        }
        iteration.setBestSoFar(bestSoFar.best());

        final Map<Candidate, Individual> individualsOfMembers = new IdentityHashMap<>();
        for(final IterationRecording.Occurrence occurrence : members) {
            final IndividualRecord individual = recording.inRanks(occurrence);
            final IndividualStub stub = stubOf(individual, number);
            individualsOfMembers.put(occurrence.candidate(), stub);
            occurrence.candidate().recordAs(stub, execution);
        }

        previousIndividuals = individualsOfMembers;

        events.publish(new IterationFinished(iteration));

        // the iteration is recorded: the members no longer need their predecessors, and
        // keeping them would keep every earlier candidate in memory
        members.forEach(occurrence -> occurrence.candidate().forgetPredecessors());

        return iteration;
    }

    /**
     * @return The stub of a record of the given iteration: the same id and values, shared
     *   input and output, a copy of the fitness, no relationships and no properties.
     */
    static IndividualStub stubOf(final IndividualRecord record, final int iteration) {
        final IndividualStub stub = MemoryFactory.eINSTANCE.createIndividualStub();
        stub.setId(record.getId());
        stub.setInput(record.getInput());
        stub.setOutput(record.getOutput());
        stub.getFitness().addAll(record.getFitness());
        stub.setIteration(iteration);

        return stub;
    }

    private static void logExhaustedBudget(final EvaluationBudgetExhaustedException exception, final int iteration) {
        log.info("{} Terminating optimisation in iteration {}.", exception.getMessage(), iteration);
    }
}
