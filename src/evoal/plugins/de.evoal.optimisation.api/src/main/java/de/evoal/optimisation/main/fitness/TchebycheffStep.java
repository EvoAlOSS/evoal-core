package de.evoal.optimisation.main.fitness;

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
 * Reduces the fitness to one component {@code tchebycheff}: the largest weighted difference
 *   of a fitness component from its reference value, {@code max_i w_i (f_i - z_i)} (DL type
 *   {@code tchebycheff}).
 * <p>
 * The value never decreases when a component grows, so a candidate with the smallest value
 *   is weakly Pareto-optimal, whatever the reference point is. With suitable weights, every
 *   Pareto-optimal candidate has the smallest value, also on parts of the front that are not
 *   convex, where a weighted sum finds none (Miettinen 1998). The reference point is fixed:
 *   the fitness of a candidate is computed once and compared with later candidates.
 * <p>
 * {@link AugmentedTchebycheffStep} adds a small multiple of the sum of the differences.
 */
@Dependent
@Named("de.evoal.optimisation.core.tchebycheff")
public class TchebycheffStep implements Scalarisation {
    /**
     * The name of the component the step returns.
     */
    public static final String COMPONENT_NAME = "tchebycheff";

    @Inject
    private AttributeHelper attributes;

    /**
     * The factor of the sum of the differences, 0 without augmentation.
     */
    private double augmentation;

    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The DL name of the step and the name of the component it returns.
     */
    private final String name;

    /**
     * The layout the step returns.
     */
    private final FitnessLayout outputLayout;

    /**
     * The reference value of each component, by the name of the component.
     */
    private Map<String, Double> referencePoint = Map.of();

    /**
     * The weights and the reference point resolved for the last layout, {@code null} before the
     *   first. All candidates of a run share the layout, which the pipeline resolves when it is
     *   built.
     */
    private Resolution resolution;

    /**
     * The weight of each component, by the name of the component.
     */
    private Map<String, Double> weights = Map.of();

    /**
     * Creates the step without configuration. CDI uses it before {@link #init(EObject)}.
     */
    public TchebycheffStep() {
        this(COMPONENT_NAME);
    }

    /**
     * Creates the step without configuration for {@link AugmentedTchebycheffStep}.
     *
     * @param name The DL name of the step and the name of the component it returns.
     */
    TchebycheffStep(final String name) {
        this.name = name;
        final FitnessComponent component = FitnessComponent.named(name);
        final List<FitnessComponent> components = List.of(component);
        this.outputLayout = new FitnessLayout(components);
    }

    /**
     * @param weights The weight of each component, by the name of the component.
     * @param referencePoint The reference value of each component, by the name of the
     *   component.
     * @throws IllegalArgumentException if there are no weights, a weight is negative, no
     *   weight is greater than 0 or a reference value is not finite.
     */
    public TchebycheffStep(final Map<String, Double> weights, final Map<String, Double> referencePoint) {
        this(COMPONENT_NAME);
        final String stepName = name();
        this.weights = ComponentValues.requireValidWeights(weights, stepName);
        this.referencePoint = requireFinite(referencePoint);
    }

    /**
     * Creates the augmented scalarisation for {@link AugmentedTchebycheffStep}.
     */
    TchebycheffStep(final String name,
                    final Map<String, Double> weights,
                    final Map<String, Double> referencePoint,
                    final double augmentation) {
        this(name);
        final String stepName = name();
        this.weights = ComponentValues.requireValidWeights(weights, stepName);
        this.referencePoint = requireFinite(referencePoint);
        this.augmentation = requireAugmentation(augmentation);
    }

    @Override
    public Fitness apply(final FitnessContext context, final Fitness current) {
        final FitnessLayout layout = current.layout();
        final Resolution resolved = resolve(layout);
        final double[] values = current.values();
        final double[] weightsOfLayout = resolved.weights();
        final double[] referencePointOfLayout = resolved.referencePoint();
        final double result = value(values, weightsOfLayout, referencePointOfLayout, augmentation);

        return new Fitness(outputLayout, new double[] {result});
    }

    /**
     * @return The evaluator of the attributes of the configuration, for the configuration of
     *   subclasses.
     */
    protected AttributeEvaluator evaluator() {
        return evaluator;
    }

    @Override
    public TchebycheffStep init(final EObject configuration) {
        final Map<String, Double> configuredWeights = ComponentValues.read(attributes, evaluator, configuration,
                                                                           "weights");
        final Map<String, Double> configuredReferencePoint = ComponentValues.read(attributes, evaluator, configuration,
                                                                                  "reference-point");

        final String stepName = name();
        this.weights = ComponentValues.requireValidWeights(configuredWeights, stepName);
        this.referencePoint = requireFinite(configuredReferencePoint);

        return this;
    }

    /**
     * @throws IllegalArgumentException if a component has no weight or no reference value,
     *   or one belongs to a component that is not part of the layout.
     */
    @Override
    public FitnessLayout layout(final FitnessLayout input) {
        resolve(input);

        return outputLayout;
    }

    /**
     * @return The DL name of the step and the name of the component it returns.
     */
    String name() {
        return name;
    }

    private double requireAugmentation(final double value) {
        // also rejects NaN
        if(!(value > 0.0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("The augmentation of '" + name() + "' must be greater than 0 and "
                                               + "finite, but is " + value + ".");
        }

        return value;
    }

    private Map<String, Double> requireFinite(final Map<String, Double> values) {
        for(final Map.Entry<String, Double> value : values.entrySet()) {
            final double referenceValue = value.getValue();
            if(!Double.isFinite(referenceValue)) {
                throw new IllegalArgumentException("The reference value of '" + value.getKey() + "' in '" + name()
                                                   + "' must be finite, but is " + value.getValue() + ".");
            }
        }

        return Map.copyOf(values);
    }

    /**
     * @return The weights and the reference point of every component of the layout.
     * @throws IllegalArgumentException if a component has no weight or no reference value, or
     *   one belongs to a component that is not part of the layout.
     */
    private Resolution resolve(final FitnessLayout layout) {
        final Resolution last = resolution;
        if(last != null && last.layout() == layout) {
            return last;
        }

        final String stepName = name();
        final double[] resolvedWeights = ComponentValues.forEveryComponent(layout, weights, stepName, "a weight");
        final double[] resolvedReferencePoint = ComponentValues.forEveryComponent(layout, referencePoint, stepName,
                                                                                  "a reference value");
        final Resolution resolved = new Resolution(layout, resolvedWeights, resolvedReferencePoint);
        resolution = resolved;

        return resolved;
    }

    /**
     * Sets the factor of the sum of the differences.
     *
     * @throws IllegalArgumentException if the factor is not greater than 0 or not finite.
     */
    void setAugmentation(final double augmentation) {
        this.augmentation = requireAugmentation(augmentation);
    }

    @Override
    public String toString() {
        return name() + " weights " + weights + ", reference point " + referencePoint
               + (augmentation == 0.0 ? "" : ", augmentation " + augmentation);
    }

    /**
     * Computes {@code max_i w_i (f_i - z_i) + rho * sum_i (f_i - z_i)}.
     *
     * @param fitness The fitness components {@code f}.
     * @param weights The weights {@code w}, one per component.
     * @param referencePoint The reference values {@code z}, one per component.
     * @param augmentation The factor {@code rho} of the sum of the differences, 0 for the
     *   plain Tchebycheff scalarisation.
     * @return The value of the scalarisation.
     */
    public static double value(final double[] fitness,
                               final double[] weights,
                               final double[] referencePoint,
                               final double augmentation) {
        double maximum = Double.NEGATIVE_INFINITY;
        double sum = 0.0;

        for(int index = 0; index < fitness.length; ++index) {
            final double difference = fitness[index] - referencePoint[index];

            maximum = Math.max(maximum, weights[index] * difference);
            sum += difference;
        }

        return augmentation == 0.0 ? maximum : maximum + augmentation * sum;
    }

    /**
     * The weights and the reference point resolved for a layout. The step replaces the whole
     *   resolution, so a thread never combines the values of one layout with another layout.
     *
     * @param layout The layout the values are resolved for.
     * @param weights The weight of every component of the layout, never changed.
     * @param referencePoint The reference value of every component of the layout, never changed.
     */
    private record Resolution(FitnessLayout layout, double[] weights, double[] referencePoint) {
    }
}
