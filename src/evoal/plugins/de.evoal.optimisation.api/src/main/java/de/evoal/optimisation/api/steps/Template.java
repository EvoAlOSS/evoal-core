package de.evoal.optimisation.api.steps;

import java.util.ArrayList;
import java.util.List;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.memory.IterationStep;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;

import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.events.RunEventDispatcher;
import de.evoal.optimisation.api.events.StepExecuted;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.ExecutedStep;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.run.Progress;
import de.evoal.optimisation.api.run.Ranking;
import de.evoal.optimisation.api.run.SearchProcedure;

/**
 * An algorithm as a composition of steps: the steps of the initialisation (iteration 0) and
 *   the steps of every further iteration. The run kernel executes the template.
 * <p>
 * After a step is executed, the template publishes a {@link StepExecuted} with the step's
 *   kind and description. The executed steps of an iteration with their outputs
 *   ({@link Step#outputs}) become the steps of its memory state ({@link Population#steps()}).
 *   A step that an exhausted evaluation budget interrupts is recorded with the outputs it
 *   has so far.
 * <p>
 * The population of an iteration consists of the {@link #members()}, by default the
 *   population of the search state, ranked by the optimisation values ({@link #ranks}).
 *   Afterwards, every member is replaced by a copy that is an identity of it
 *   ({@link Candidate#survivor()}): a member that no step replaces is recorded as the same
 *   candidate in the next iteration, also if the next iteration is interrupted by
 *   an exhausted evaluation budget. Its age grows by one.
 */
public class Template implements SearchProcedure {
    /**
     * Publishes the executed steps, set by the kernel in {@link #initialise(RunEventDispatcher)}.
     */
    private RunEventDispatcher events;

    /**
     * The executed steps since the last population.
     */
    private final List<ExecutedStep> executedSteps = new ArrayList<>();

    /**
     * The steps of the initialisation.
     */
    private final List<Step> initialisation;

    /**
     * The steps of an iteration.
     */
    private final List<Step> iteration;

    /**
     * The state of the search.
     */
    private final SearchState state = new SearchState();

    /**
     * @param initialisation The steps of the initialisation.
     * @param iteration The steps of an iteration.
     */
    public Template(final List<Step> initialisation, final List<Step> iteration) {
        this.initialisation = List.copyOf(initialisation);
        this.iteration = List.copyOf(iteration);
    }

    private void execute(final List<Step> steps) {
        for(final Step step : steps) {
            try {
                step.execute(state);
            } catch(final EvaluationBudgetExhaustedException e) {
                // the memory model shows what the interrupted step produced so far
                record(step);
                throw e;
            }

            record(step);
            events.publish(new StepExecuted(state.getIteration(), toIterationStep(step)));
        }
    }

    @Override
    public void initialise(final RunEventDispatcher events) {
        this.events = events;
        state.startIteration(0);
        execute(initialisation);
    }

    @Override
    public Progress iterate(final int number) {
        state.startIteration(number);
        execute(iteration);

        return state.isStopped() ? Progress.STOP : Progress.CONTINUE;
    }

    /**
     * @return The members of the current population: by default, the population of the
     *   search state. Templates whose state lives elsewhere (e.g. the particles of a swarm)
     *   describe it here.
     */
    protected List<Candidate> members() {
        return state.getPopulation();
    }

    /**
     * @throws IllegalArgumentException if a member of the population is not evaluated.
     */
    @Override
    public Population population() {
        final List<Candidate> candidates = members();

        final Population population = new Population(candidates, ranks(candidates), executedSteps);
        executedSteps.clear();

        // a member that stays in the population is the same, one iteration older candidate in
        // the next iteration
        final List<Candidate> unchanged = candidates.stream()
                                                    .map(Candidate::survivor)
                                                    .toList();
        state.setPopulation(unchanged);

        return population;
    }

    /**
     * @param members The evaluated members of the population.
     * @return The member indices of every rank, the best rank first: by default, ranked by the
     *   optimisation values ({@link Ranking#byValue}). Algorithms whose values are only
     *   partially ordered rank the members themselves, e.g. into non-dominated fronts.
     */
    protected List<List<Integer>> ranks(final List<Candidate> members) {
        final List<OptimisationValue> values = members.stream()
                                                      .map(Candidate::value)
                                                      .toList();

        return Ranking.byValue(values);
    }

    /**
     * Records the executed step with its outputs.
     */
    private void record(final Step step) {
        final List<Candidate> outputs = step.outputs(state);
        executedSteps.add(new ExecutedStep(step.kind(), step.description(), outputs));
    }

    /**
     * @return The search state, e.g., for tests.
     */
    public SearchState state() {
        return state;
    }

    /**
     * @return The step for the event, whose description is "kind: description".
     */
    private static IterationStep toIterationStep(final Step step) {
        final UnorderedIterationStep executed = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
        final String description = step.kind() + ": " + step.description();
        executed.setDescription(description);

        return executed;
    }
}
