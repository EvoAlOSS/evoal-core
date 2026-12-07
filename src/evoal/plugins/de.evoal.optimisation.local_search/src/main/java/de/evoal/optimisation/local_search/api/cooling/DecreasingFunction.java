package de.evoal.optimisation.local_search.api.cooling;

import de.evoal.models.core.cdi.EvoalComponent;

/**
 * Decreases a value after every iteration, e.g., the temperature of simulated annealing or the
 *   threshold of threshold accepting.
 */
public interface DecreasingFunction extends EvoalComponent<DecreasingFunction> {
    /**
     * @param currentValue The value during the iteration.
     * @param initialValue The value at the start of the run.
     * @param iteration The number of the iteration that ends, 1 for the first one.
     * @return The value of the next iteration, not negative.
     */
    double decrease(final double currentValue, final double initialValue, final int iteration);
}
