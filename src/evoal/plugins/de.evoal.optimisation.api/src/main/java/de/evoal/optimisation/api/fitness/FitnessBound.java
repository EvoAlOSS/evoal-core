package de.evoal.optimisation.api.fitness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

/**
 * The pessimistic confidence bound of the fitness of a candidate with several samples, by
 *   which the rule {@code 'best-confidence-bound'} chooses the best candidate so far: per
 *   component, the fitness plus a weight times the standard error of the component over the
 *   fitness of the single samples. The memory model records it ({@value #FITNESS_BOUND}).
 *
 * @param fitness The bounded fitness, canonical like every fitness (smaller is better).
 * @param value The optimisation value of the bounded fitness, computed by the comparator.
 */
public record FitnessBound(Fitness fitness, OptimisationValue value) {
    /**
     * The property of an individual with the bound of every component of the fitness.
     */
    public static final String FITNESS_BOUND = "fitness-bound";

    /**
     * Requires both parts.
     */
    public FitnessBound {
        Objects.requireNonNull(fitness, "fitness");
        Objects.requireNonNull(value, "value");
    }

    /**
     * @return The property of the individual: the bound of every component of the fitness,
     *   in the order of the components.
     */
    public Map<String, Object> toProperties() {
        final double[] values = fitness.values();
        final List<Double> bounds = Arrays.stream(values)
                                          .boxed()
                                          .toList();

        return Map.of(FITNESS_BOUND, bounds);
    }
}
