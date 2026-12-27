package de.evoal.surrogate.adaption.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import de.evoal.models.core.ecore.Space;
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
 * For a target goal the step adapts the canonical value directly: the distance of the
 *   objective from the target, the value that both papers of the adaptions adapt (Plump et al.
 *   2021 and 2022). For a {@code minimise} or {@code maximise} goal it converts the canonical
 *   value back into the value of the objective, adapts it and converts the result back. This
 *   is an extension of EvoAl beyond the papers with its limits, e.g. for {@code maximise} the
 *   effect of an adaption is inverted. Chained adaptions see the result of the previous one.
 *   The candidate and the prediction of the surrogate come from the {@link FitnessContext}.
 * <p>
 * The surrogate is the optimisation function of the current run, or the function of the
 *   problem if the optimisation function is a {@code 'problem-function'}, whose class is or
 *   extends {@link ProblemOptimisationFunction}, so a subtype counts as one. The step follows the
 *   delegates of the functions that wrap others ({@link WrappingFunction}). A
 *   {@code 'noisy-function'} or a {@code 'mixed-function'} on the way to the surrogate is not
 *   supported yet: the value of a noisy function is no prediction of the model, and a part of a
 *   mixed function may predict outputs that another part delivers. {@code evoal-lang} rejects such a function and
 *   an optimisation function that reaches no surrogate before the run, with the messages of this class
 *   ({@code checks/types/surrogate-adaption.ts}), so {@link #surrogateOf} only guards what it cannot decide.
 * <p>
 * The surrogate is looked up, and the information stored with it is read, when the pipeline is
 *   built. The step gets the goals of the fitness and adapts those among the outputs of the
 *   surrogate, so a model without the information one of these goals needs fails at the start
 *   of the run. An output that is no goal does not matter.
 */
public abstract class AdaptionStep implements RequiresObjectiveUnits {
    /**
     * The positions of the adapted components in {@link #resolvedLayout}.
     */
    private int[] adaptedIndices;

    /**
     * The objectives this step adapts, by name, {@code null} until the step is prepared.
     */
    private Set<String> adaptedObjectives;

    @Inject
    private EvaluationService evaluations;

    /**
     * The layout {@link #adaptedIndices} was resolved for. All candidates of a run share it.
     */
    private FitnessLayout resolvedLayout;

    /**
     * Adapts the value of a goal.
     *
     * @param context The candidate ({@link FitnessContext#input()}) and the result of the optimisation function for it
     *   ({@link FitnessContext#objectives()}), the prediction of the surrogate.
     * @param goal The goal of the adapted objective.
     * @param value The value to adapt, possibly adapted by previous steps: the distance from the target for a target
     *   goal, the value of the objective for a minimise or maximise goal.
     * @return The adapted value.
     */
    protected abstract double adapt(FitnessContext context, Goal goal, double value);

    /**
     * @return The canonical value of the goal after the adaption: a target distance is adapted directly, the value of a
     *   minimise or maximise goal is converted into the value of its objective and back.
     */
    private double adaptCanonical(final FitnessContext context, final Goal goal, final double canonical) {
        if(goal instanceof Goal.Target) {
            return adapt(context, goal, canonical);
        }

        final double objectiveValue = DirectionStep.toObjective(goal, canonical);
        final double adaptedValue = adapt(context, goal, objectiveValue);

        return DirectionStep.toCanonical(goal, adaptedValue);
    }

    /**
     * Prepares the step at the first call and resolves the positions of the adapted components in the layout.
     *
     * @return The positions of the components whose goal the step adapts.
     */
    private int[] adaptedIndicesOf(final FitnessLayout layout) {
        if(layout == resolvedLayout) {
            return adaptedIndices;
        }

        if(adaptedObjectives == null) {
            final List<Goal> goals = goalsOf(layout);
            final Set<String> prepared = prepare(goals);
            adaptedObjectives = Set.copyOf(prepared);
        }

        final List<Integer> indices = new ArrayList<>();
        for(int index = 0; index < layout.size(); ++index) {
            final FitnessComponent component = layout.component(index);
            final boolean isAdapted = component.goal()
                                               .map(Goal::name)
                                               .filter(adaptedObjectives::contains)
                                               .isPresent();

            if(isAdapted) {
                indices.add(index);
            }
        }

        adaptedIndices = indices.stream()
                                .mapToInt(Integer::intValue)
                                .toArray();
        resolvedLayout = layout;

        return adaptedIndices;
    }

    @Override
    public Fitness apply(final FitnessContext context, final Fitness current) {
        final FitnessLayout layout = current.layout();
        final int[] indices = adaptedIndicesOf(layout);
        final double[] values = current.values();

        for(final int index : indices) {
            final FitnessComponent component = layout.component(index);
            final Goal goal = component.goal().orElseThrow();

            values[index] = adaptCanonical(context, goal, values[index]);
        }

        return new Fitness(layout, values);
    }

    /**
     * @param component A component of the run, e.g. an optimisation function or the distance of a target goal.
     * @return The bean name of the component's class or of the first superclass that has one.
     */
    protected static Optional<String> beanNameOf(final Object component) {
        for(Class<?> type = component.getClass(); type != null; type = type.getSuperclass()) {
            final Named name = type.getAnnotation(Named.class);
            if(name != null) {
                return Optional.of(name.value());
            }
        }

        return Optional.empty();
    }

    /**
     * @param goals The goals of the fitness.
     * @param outputs The outputs of the surrogate model.
     * @return The names of the goals that are outputs of the model.
     */
    protected static Set<String> goalsAmongOutputs(final List<Goal> goals, final Space outputs) {
        return goals.stream()
                    .map(Goal::name)
                    .filter(name -> outputs.find(name).isPresent())
                    .collect(Collectors.toSet());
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

    /**
     * @throws IllegalArgumentException if the step cannot adapt one of the goals, naming it.
     * @throws IllegalStateException if the surrogate model lacks the information the step
     *   needs for a goal, or if the step finds no surrogate it supports.
     */
    @Override
    public FitnessLayout layout(final FitnessLayout input) {
        adaptedIndicesOf(input);

        return input;
    }

    /**
     * @return The error for an optimisation function that reaches no surrogate, naming the function.
     */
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

    /**
     * Reads the information the step needs for the goals among the outputs of the surrogate
     *   model. It is called once, when the pipeline is built, with the goals of the first
     *   layout.
     *
     * @param goals The goals of the fitness, in the order of its components.
     * @return The names of the objectives the step adapts: the goals among the outputs of the
     *   surrogate.
     * @throws IllegalArgumentException if the step cannot adapt one of these goals, e.g. because of the distance of a
     *   target goal, naming the goal.
     * @throws IllegalStateException if the surrogate model lacks the information for one of
     *   these goals, naming the goal.
     */
    protected abstract Set<String> prepare(List<Goal> goals);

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

    /**
     * @param component A component of the run, e.g. an optimisation function or the distance of a target goal.
     * @return The DL type of the component in quotes, taken from the bean name {@code <module>.<type>} of its class,
     *   or the name of its class if it has no bean name.
     */
    protected static String typeNameOf(final Object component) {
        final Optional<String> beanName = beanNameOf(component);
        if(beanName.isEmpty()) {
            return "'" + component.getClass().getName() + "'";
        }

        final String qualifiedName = beanName.get();
        final int startOfType = qualifiedName.lastIndexOf('.') + 1;
        final String typeName = qualifiedName.substring(startOfType);

        return "'" + typeName + "'";
    }
}
