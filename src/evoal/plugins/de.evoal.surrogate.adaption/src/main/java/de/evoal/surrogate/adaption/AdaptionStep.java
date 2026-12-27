package de.evoal.surrogate.adaption;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.WrappingFunction;
import de.evoal.optimisation.api.fitness.DirectionStep;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.RequiresObjectiveUnits;
import de.evoal.optimisation.main.fitness.ProblemOptimisationFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.SurrogateModelProvider;

/**
 * Base class of the surrogate adaptions: fitness steps that adapt the components of the
 *   objectives predicted by the surrogate model, depending on how reliable the prediction
 *   is. Other components stay unchanged.
 * <p>
 * The adaption formulas work on objective values (see #288 for their redefinition on the
 *   canonical fitness). So a step converts the canonical value of a component back into the
 *   value of its objective, adapts it and converts the result back. This is only possible
 *   for {@code minimise} and {@code maximise} goals; components of target goals are
 *   rejected. Chained adaptions see the result of the previous one.
 * <p>
 * The surrogate is the optimisation function of the current run, or the function of the
 *   problem if the optimisation function is a {@code 'problem-function'}, whose class is or
 *   extends {@link ProblemOptimisationFunction}, so a subtype counts as one. The step follows the
 *   delegates of the functions that wrap others ({@link WrappingFunction}). A
 *   {@code 'noisy-function'} or a {@code 'mixed-function'} on the way to the surrogate is not
 *   supported yet: the value of a noisy function is no prediction of the model, and a part of a
 *   mixed function may predict outputs that another part delivers.
 * <p>
 * The surrogate is looked up, and the information stored with it is read, when the pipeline is
 *   built. The step gets the goals of the fitness and adapts those among the outputs of the
 *   surrogate, so a model without the information one of these goals needs fails at the start
 *   of the run. An output that is no goal does not matter.
 */
public abstract class AdaptionStep implements RequiresObjectiveUnits {
    @Inject
    private EvaluationService evaluations;

    /**
     * The positions of the adapted components in {@link #resolvedLayout}.
     */
    private int[] adaptedIndices;

    /**
     * The objectives this step adapts, by name; {@code null} until the step is prepared.
     */
    private Set<String> adaptedObjectives;

    /**
     * The layout {@link #adaptedIndices} was resolved for; all candidates of a run share it.
     */
    private FitnessLayout resolvedLayout;

    @Override
    public Fitness apply(final FitnessContext context, final Fitness current) {
        final FitnessLayout layout = current.layout();
        final int[] indices = adaptedIndicesOf(layout);
        final double[] values = current.values();

        for(final int index : indices) {
            final FitnessComponent component = layout.component(index);
            final Goal goal = component.goal().orElseThrow();
            final double objectiveValue = DirectionStep.toObjective(goal, values[index]);
            final double adaptedValue = adapt(context.input(), goal.name(), objectiveValue);

            values[index] = DirectionStep.toCanonical(goal, adaptedValue);
        }

        return new Fitness(layout, values);
    }

    /**
     * @throws IllegalArgumentException if an adapted objective has a target goal.
     * @throws IllegalStateException if the surrogate model lacks the information the step
     *   needs for a goal, or if the step finds no surrogate it supports.
     */
    @Override
    public FitnessLayout layout(final FitnessLayout input) {
        adaptedIndicesOf(input);

        return input;
    }

    /**
     * Adapts the value of an objective.
     *
     * @param candidate The candidate (a point of the search space).
     * @param objective The name of the adapted objective.
     * @param value The value of the objective, possibly adapted by previous steps.
     * @return The adapted value of the objective.
     */
    protected abstract double adapt(TypedEObject candidate, String objective, double value);

    /**
     * Reads the information the step needs for the goals among the outputs of the surrogate
     *   model. It is called once, when the pipeline is built, with the goals of the first
     *   layout.
     *
     * @param goals The goals of the fitness, in the order of its components.
     * @return The names of the objectives the step adapts: the goals among the outputs of the
     *   surrogate.
     * @throws IllegalStateException if the surrogate model lacks the information for one of
     *   these goals, naming the goal.
     */
    protected abstract Set<String> prepare(List<Goal> goals);

    /**
     * @return The surrogate model of the current run.
     * @throws IllegalStateException if the optimisation function is not backed by a
     *   surrogate model that the step supports (see {@link #surrogateOf}).
     */
    protected ModelFunctionData surrogate() {
        final OptimisationFunction function = evaluations.optimisationFunction();

        return surrogateOf(function);
    }

    /**
     * Finds the surrogate model behind an optimisation function: the function itself, or the
     *   first surrogate among the delegates of a function that wraps others, depth first in
     *   the order of the delegates.
     *
     * @param function The optimisation function of the run.
     * @return The surrogate model.
     * @throws IllegalStateException if the function reaches no surrogate, or if a function
     *   other than a {@code 'problem-function'} or a subtype of it wraps it, e.g. a
     *   {@code 'noisy-function'} or a {@code 'mixed-function'}, naming that function.
     */
    static ModelFunctionData surrogateOf(final OptimisationFunction function) {
        final List<OptimisationFunction> path = pathToSurrogate(function).orElseThrow(() -> noSurrogate(function));
        final List<OptimisationFunction> wrappers = path.subList(0, path.size() - 1);
        wrappers.forEach(AdaptionStep::requireSupportedWrapper);

        final SurrogateModelProvider provider = (SurrogateModelProvider) path.getLast();

        return provider.getModelFunctionData();
    }

    private int[] adaptedIndicesOf(final FitnessLayout layout) {
        if(layout == resolvedLayout) {
            return adaptedIndices;
        }

        if(adaptedObjectives == null) {
            final List<Goal> goals = goalsOf(layout);
            adaptedObjectives = Set.copyOf(prepare(goals));
        }

        final List<Integer> indices = new ArrayList<>();
        for(int index = 0; index < layout.size(); ++index) {
            final FitnessComponent component = layout.component(index);
            final boolean isAdapted = component.goal()
                                               .map(Goal::name)
                                               .filter(adaptedObjectives::contains)
                                               .isPresent();

            if(isAdapted) {
                requireNoTarget(component);
                indices.add(index);
            }
        }

        adaptedIndices = indices.stream()
                                .mapToInt(Integer::intValue)
                                .toArray();
        resolvedLayout = layout;

        return adaptedIndices;
    }

    /**
     * @return The bean name of the function's class or of the first superclass that has one.
     */
    private static Optional<String> beanNameOf(final OptimisationFunction function) {
        for(Class<?> type = function.getClass(); type != null; type = type.getSuperclass()) {
            final Named name = type.getAnnotation(Named.class);
            if(name != null) {
                return Optional.of(name.value());
            }
        }

        return Optional.empty();
    }

    /**
     * @return The goals of the components, in the order of the layout.
     */
    private static List<Goal> goalsOf(final FitnessLayout layout) {
        return layout.components()
                     .stream()
                     .map(FitnessComponent::goal)
                     .flatMap(Optional::stream)
                     .toList();
    }

    private static IllegalStateException noSurrogate(final OptimisationFunction function) {
        final String type = typeNameOf(function);

        return new IllegalStateException("The surrogate adaption needs a 'surrogate' as optimisation function or as the"
                                         + " function of a 'problem-function', but the optimisation function " + type
                                         + " has none.");
    }

    /**
     * @return The functions from the function to the first surrogate it reaches, both included, depth first in the
     *   order of the delegates. Empty if it reaches none.
     */
    private static Optional<List<OptimisationFunction>> pathToSurrogate(final OptimisationFunction function) {
        if(function instanceof SurrogateModelProvider) {
            return Optional.of(List.of(function));
        }

        if(!(function instanceof WrappingFunction wrapper)) {
            return Optional.empty();
        }

        for(final OptimisationFunction delegate : wrapper.delegates()) {
            final Optional<List<OptimisationFunction>> rest = pathToSurrogate(delegate);
            if(rest.isPresent()) {
                final List<OptimisationFunction> path = new ArrayList<>();
                path.add(function);
                path.addAll(rest.get());

                return Optional.of(path);
            }
        }

        return Optional.empty();
    }

    private void requireNoTarget(final FitnessComponent component) {
        final Goal goal = component.goal().orElseThrow();

        if(goal instanceof Goal.Target) {
            throw new IllegalArgumentException("'" + this + "' cannot adapt '" + component.name() + "', which has a"
                                               + " target goal. The adaption formulas are only defined for minimise"
                                               + " and maximise goals (see #288).");
        }
    }

    /**
     * @throws IllegalStateException if the function is no {@code 'problem-function'} or subtype of it, i.e. its class
     *   neither is nor extends {@link ProblemOptimisationFunction}, naming it.
     */
    private static void requireSupportedWrapper(final OptimisationFunction wrapper) {
        if(wrapper instanceof ProblemOptimisationFunction) {
            return;
        }

        final String type = typeNameOf(wrapper);
        throw new IllegalStateException("The surrogate adaption does not support a 'surrogate' inside " + type
                                        + " yet. Use the 'surrogate' as optimisation function or as the function of a"
                                        + " 'problem-function'.");
    }

    /**
     * @return The DL type of the function in quotes, taken from the bean name {@code <module>.<type>} of its class,
     *   or the name of its class if it has no bean name.
     */
    private static String typeNameOf(final OptimisationFunction function) {
        final Optional<String> beanName = beanNameOf(function);
        if(beanName.isEmpty()) {
            return "'" + function.getClass().getName() + "'";
        }

        final String qualifiedName = beanName.get();
        final int startOfType = qualifiedName.lastIndexOf('.') + 1;
        final String typeName = qualifiedName.substring(startOfType);

        return "'" + typeName + "'";
    }
}
