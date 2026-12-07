package de.evoal.optimisation.main.fitness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Scalarisation;

/**
 * Reduces the fitness to one component {@code weighted-sum}: the sum of the fitness
 *   components multiplied by their weights (DL type {@code 'weighted-sum'}).
 * <p>
 * Every component has exactly one weight. The weights are not negative and at least one is
 *   greater than 0, so the sum keeps the canonical direction. With {@code normalise}, the
 *   weights are divided by their sum (the usual definition of the weighted sum). This only
 *   changes the scale of the fitness, not the order of the candidates.
 */
@Dependent
@Named("de.evoal.optimisation.core.weighted-sum")
public class WeightedSumStep implements Scalarisation {
    /**
     * The name of the component the step returns.
     */
    public static final String COMPONENT_NAME = "weighted-sum";

    /**
     * The layout the step returns.
     */
    private static final FitnessLayout OUTPUT_LAYOUT = outputLayout();

    @Inject
    private AttributeHelper attributes;

    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Whether the weights are divided by their sum.
     */
    private boolean normalise;

    /**
     * The weights resolved for the last layout, {@code null} before the first. All candidates of
     *   a run share the layout, which the pipeline resolves when it is built.
     */
    private Resolution resolution;

    /**
     * The weight of each component, by the name of the component.
     */
    private Map<String, Double> weights = Map.of();

    /**
     * Creates the step without configuration. CDI uses it before {@link #init(EObject)}.
     */
    public WeightedSumStep() {
    }

    /**
     * @param weights The weight of each component, by the name of the component.
     * @param normalise Whether the weights are divided by their sum.
     * @throws IllegalArgumentException if there are no weights, a weight is negative or no
     *   weight is greater than 0.
     */
    public WeightedSumStep(final Map<String, Double> weights, final boolean normalise) {
        this.weights = ComponentValues.requireValidWeights(weights, COMPONENT_NAME);
        this.normalise = normalise;
    }

    @Override
    public Fitness apply(final FitnessContext context, final Fitness current) {
        final FitnessLayout layout = current.layout();
        final double[] componentWeights = weightsOf(layout);
        double sum = 0.0;

        for(int index = 0; index < componentWeights.length; ++index) {
            sum += componentWeights[index] * current.value(index);
        }

        return new Fitness(OUTPUT_LAYOUT, new double[] {sum});
    }

    @Override
    public WeightedSumStep init(final EObject configuration) {
        final Map<String, Double> configuredWeights = ComponentValues.read(attributes, evaluator, configuration,
                                                                           "weights");
        this.weights = ComponentValues.requireValidWeights(configuredWeights, COMPONENT_NAME);
        this.normalise = evaluator.attributeToBoolean(configuration, "normalise");

        return this;
    }

    /**
     * @throws IllegalArgumentException if a component has no weight, or a weight belongs to a
     *   component that is not part of the layout.
     */
    @Override
    public FitnessLayout layout(final FitnessLayout input) {
        weightsOf(input);

        return OUTPUT_LAYOUT;
    }

    private static double[] normalised(final double[] componentWeights) {
        final double total = Arrays.stream(componentWeights)
                                   .sum();

        return Arrays.stream(componentWeights)
                     .map(weight -> weight / total)
                     .toArray();
    }

    /**
     * @return The layout with the single component {@code weighted-sum}.
     */
    private static FitnessLayout outputLayout() {
        final FitnessComponent component = FitnessComponent.named(COMPONENT_NAME);
        final List<FitnessComponent> components = List.of(component);

        return new FitnessLayout(components);
    }

    @Override
    public String toString() {
        return "weighted-sum " + weights + (normalise ? " (normalised)" : "");
    }

    /**
     * @return The weight of every component of the layout, normalised if configured.
     * @throws IllegalArgumentException if a component has no weight, or a weight belongs to a
     *   component that is not part of the layout.
     */
    private double[] weightsOf(final FitnessLayout layout) {
        final Resolution last = resolution;
        if(last != null && last.layout() == layout) {
            return last.weights();
        }

        final double[] componentWeights = ComponentValues.forEveryComponent(layout, weights, COMPONENT_NAME,
                                                                            "a weight");
        final double[] resolvedWeights = normalise ? normalised(componentWeights) : componentWeights;
        resolution = new Resolution(layout, resolvedWeights);

        return resolvedWeights;
    }

    /**
     * The weights resolved for a layout. The step replaces the whole resolution, so a thread
     *   never combines the weights of one layout with another layout.
     *
     * @param layout The layout the weights are resolved for.
     * @param weights The weight of every component of the layout, never changed.
     */
    private record Resolution(FitnessLayout layout, double[] weights) {
    }
}
