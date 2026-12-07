package de.evoal.optimisation.main.fitness;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;

/**
 * Reads a value per fitness component from an array of {@code 'variable'} instances
 *   ({@code var}: the objective, {@code val}: the value), as used by the configured fitness
 *   steps. A component is identified by the name of its objective. Also checks the values
 *   that the scalarisations need for every component.
 */
final class ComponentValues {
    private ComponentValues() {
    }

    /**
     * Arranges values that are given for every component in the order of a layout.
     *
     * @param layout The components of the fitness.
     * @param values The value of each component, by the name of the component.
     * @param step The DL name of the step, for the error message.
     * @param kind What a value is, for the error message, e.g. {@code "a weight"}.
     * @return The value of every component, in the order of the layout.
     * @throws IllegalArgumentException if a component has no value, or a value belongs to a
     *   component that is not part of the layout.
     */
    static double[] forEveryComponent(final FitnessLayout layout,
                                      final Map<String, Double> values,
                                      final String step,
                                      final String kind) {
        final List<String> withoutValue = layout.components()
                                                .stream()
                                                .map(FitnessComponent::name)
                                                .filter(name -> !values.containsKey(name))
                                                .toList();

        if(!withoutValue.isEmpty()) {
            throw new IllegalArgumentException("'" + step + "' needs " + kind + " for every component, but has none "
                                               + "for " + withoutValue + ".");
        }

        final double[] result = new double[layout.size()];

        for(final Map.Entry<String, Double> value : values.entrySet()) {
            final String name = value.getKey();
            final int index = layout.indexOf(name);
            result[index] = value.getValue();
        }

        return result;
    }

    /**
     * @param attributes Looks up the attributes.
     * @param evaluator Evaluates the values.
     * @param configuration The configuration of the step.
     * @param attributeName The name of the array of {@code 'variable'} instances.
     * @return The value of each listed component, in the order of the configuration.
     * @throws IllegalArgumentException if a component is listed more than once.
     */
    static Map<String, Double> read(final AttributeHelper attributes,
                                    final AttributeEvaluator evaluator,
                                    final EObject configuration,
                                    final String attributeName) {
        final List<EObject> variables = attributes.lookup(configuration, attributeName);
        final Map<String, Double> values = new LinkedHashMap<>();

        for(final EObject variable : variables) {
            final EStructuralFeature objective = attributes.lookup(variable, "var");
            final String name = objective.getName();
            final double value = evaluator.attributeToDouble(variable, "val");
            final Double previous = values.put(name, value);

            if(previous != null) {
                throw new IllegalArgumentException("The objective '" + name + "' is listed more than once in '"
                                                   + attributeName + "'.");
            }
        }

        return values;
    }

    /**
     * Checks the weights of a scalarisation: at least one weight, none negative, and at least
     *   one greater than 0, so the scalarisation keeps the canonical direction.
     *
     * @param weights The weight of each component, by the name of the component.
     * @param step The DL name of the step, for the error message.
     * @return An unmodifiable copy of the weights.
     * @throws IllegalArgumentException if the weights are invalid.
     */
    static Map<String, Double> requireValidWeights(final Map<String, Double> weights, final String step) {
        if(weights.isEmpty()) {
            throw new IllegalArgumentException("'" + step + "' needs a weight for every component, but lists none.");
        }

        for(final Map.Entry<String, Double> weight : weights.entrySet()) {
            final double value = weight.getValue();

            // also rejects NaN
            if(!(value >= 0.0)) {
                throw new IllegalArgumentException("The weight of '" + weight.getKey()
                                                   + "' in '" + step + "' must not be negative, but is " + value + ".");
            }
        }

        final boolean hasPositiveWeight = weights.values()
                                                 .stream()
                                                 .anyMatch(value -> value > 0.0);

        if(!hasPositiveWeight) {
            throw new IllegalArgumentException("At least one weight in '" + step + "' must be greater than 0.");
        }

        return Map.copyOf(weights);
    }
}
