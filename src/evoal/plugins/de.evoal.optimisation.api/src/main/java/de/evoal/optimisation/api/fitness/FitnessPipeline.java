package de.evoal.optimisation.api.fitness;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.constraints.ViolationRecord;

/**
 * Computes the fitness of a candidate from its objectives.
 * <p>
 * The pipeline starts with the objectives as {@code double}s, one component per goal
 *   (integers up to 2^53 are exact). Then the steps run in order: first the
 *   {@link DirectionStep}, which converts the objectives into the canonical direction
 *   (minimisation), then the steps configured in {@code 'fitness-pipeline'}, in their
 *   order. The layouts of the steps are folded when the pipeline is built, so the
 *   components of the final fitness are known before the first evaluation.
 */
public final class FitnessPipeline {
    /**
     * The goals of the problem.
     */
    private final Goals goals;

    /**
     * The components of the fitness before the first step: one per goal.
     */
    private final FitnessLayout initialLayout;

    /**
     * The components of the fitness the pipeline returns.
     */
    private final FitnessLayout layout;

    /**
     * The steps, in the order in which they run.
     */
    private final List<FitnessStep> steps;

    /**
     * @param goals The goals of the problem.
     * @param configuredSteps The steps configured in {@code 'fitness-pipeline'}, in their
     *   order. They run after the direction step.
     * @throws IllegalArgumentException if a {@link Scalarisation} is not the last step, or a
     *   step that {@link RequiresObjectiveUnits requires the units of the objectives} runs
     *   after one that {@link ChangesUnits changes them}.
     */
    public FitnessPipeline(final Goals goals, final List<FitnessStep> configuredSteps) {
        requireScalarisationIsLast(configuredSteps);
        requireObjectiveUnits(configuredSteps);

        this.goals = goals;
        this.initialLayout = FitnessLayout.of(goals);
        final Stream<FitnessStep> directionStep = Stream.of(new DirectionStep());
        final Stream<FitnessStep> laterSteps = configuredSteps.stream();
        this.steps = Stream.concat(directionStep, laterSteps)
                           .toList();
        this.layout = foldLayouts();
    }

    /**
     * Computes the fitness of a candidate.
     *
     * @param input The candidate (a point of the search space).
     * @param objectives The result of the optimisation function for the candidate.
     * @return The fitness.
     * @throws IllegalStateException if a step returns a fitness with other components than
     *   it declared.
     */
    public Fitness apply(final TypedEObject input, final TypedEObject objectives) {
        return apply(input, objectives, ViolationRecord.NONE);
    }

    /**
     * Computes the fitness of a candidate.
     *
     * @param input The candidate (a point of the search space).
     * @param objectives The result of the optimisation function for the candidate.
     * @param violations How far the candidate violates the constraints of the problem.
     * @return The fitness.
     * @throws IllegalStateException if a step returns a fitness with other components than
     *   it declared.
     */
    public Fitness apply(final TypedEObject input, final TypedEObject objectives, final ViolationRecord violations) {
        final FitnessContext context = new FitnessContext(input, objectives, goals, violations);
        Fitness fitness = toInitialFitness(objectives);

        for(final FitnessStep step : steps) {
            fitness = step.apply(context, fitness);
        }

        final FitnessLayout returnedLayout = fitness.layout();
        if(!layout.equals(returnedLayout)) {
            throw new IllegalStateException("The fitness pipeline returned the components " + returnedLayout
                                            + " instead of " + layout + ".");
        }

        return fitness;
    }

    private FitnessLayout foldLayouts() {
        FitnessLayout result = initialLayout;

        for(final FitnessStep step : steps) {
            result = step.layout(result);
        }

        return result;
    }

    /**
     * @return The goals of the problem.
     */
    public Goals goals() {
        return goals;
    }

    /**
     * @return The components of the fitness the pipeline returns.
     */
    public FitnessLayout layout() {
        return layout;
    }

    /**
     * Checks that no step that requires the units of the objectives runs after a step that
     *   changes them. {@code evoal-lang} checks this before the run for the steps of core and the
     *   surrogate adaptions, decided by their DL types ({@code checks/fitness-component-checks.ts}),
     *   so this guards the steps of plugins, whose class tells.
     */
    private static void requireObjectiveUnits(final List<FitnessStep> configuredSteps) {
        final int numberOfSteps = configuredSteps.size();
        final int firstUnitChange = IntStream.range(0, numberOfSteps)
                                             .filter(index -> configuredSteps.get(index) instanceof ChangesUnits)
                                             .findFirst()
                                             .orElse(numberOfSteps);
        final List<FitnessStep> misplaced = configuredSteps.subList(firstUnitChange, numberOfSteps)
                                                           .stream()
                                                           .filter(RequiresObjectiveUnits.class::isInstance)
                                                           .toList();

        if(!misplaced.isEmpty()) {
            final FitnessStep unitChange = configuredSteps.get(firstUnitChange);

            throw new IllegalArgumentException("The steps " + misplaced + " work in the units of the objectives and"
                                               + " must run before '" + unitChange + "', which changes the units.");
        }
    }

    /**
     * Checks that only the last step is a {@link Scalarisation}, so a pipeline has at most
     *   one. {@code evoal-lang} checks this before the run for the subtypes of the DL type
     *   {@code scalarisation} ({@code checks/fitness-component-checks.ts}), so this guards the
     *   steps of plugins, whose class tells.
     */
    private static void requireScalarisationIsLast(final List<FitnessStep> configuredSteps) {
        final int lastIndex = configuredSteps.size() - 1;
        final boolean scalarisationBeforeLast = IntStream.range(0, lastIndex)
                                                         .mapToObj(configuredSteps::get)
                                                         .anyMatch(Scalarisation.class::isInstance);

        if(scalarisationBeforeLast) {
            throw new IllegalArgumentException("A scalarisation must be the last step of 'fitness-pipeline', and a"
                                               + " pipeline has at most one: " + configuredSteps + ".");
        }
    }

    /**
     * @return The steps, in the order in which they run.
     */
    public List<FitnessStep> steps() {
        return steps;
    }

    private Fitness toInitialFitness(final TypedEObject objectives) {
        final int numberOfGoals = goals.size();
        final double[] values = new double[numberOfGoals];

        for(int index = 0; index < values.length; ++index) {
            final Goal goal = goals.get(index);
            final EStructuralFeature objective = goal.objective();

            values[index] = objectives.eGetAsDouble(objective);
        }

        return new Fitness(initialLayout, values);
    }
}
