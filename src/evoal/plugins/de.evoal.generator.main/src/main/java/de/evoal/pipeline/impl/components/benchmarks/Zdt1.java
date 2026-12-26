package de.evoal.pipeline.impl.components.benchmarks;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The benchmark ZDT1 (DL type {@code zdt1}), a {@link ZdtBenchmark} with
 *   h = 1 - sqrt(f_1 / g):
 * <ul>
 *   <li>f_1 = x_1,</li>
 *   <li>g = 1 + 9 / (n - 1) * (x_2 + ... + x_n),</li>
 *   <li>f_2 = g * (1 - sqrt(f_1 / g)).</li>
 * </ul>
 * The Pareto-optimal front is f_2 = 1 - sqrt(f_1) for f_1 in [0, 1] (all x_i = 0 for i >= 2),
 *   which is convex.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.zdt1")
public class Zdt1 extends ZdtBenchmark {
    /**
     * Creates the benchmark.
     */
    public Zdt1() {
        super(BenchmarkCounts.ZDT1);
    }

    @Override
    protected double h(final double f1, final double g) {
        // Math.sqrt is exactly rounded (IEEE 754), so it gives the same result on every platform
        return 1.0 - Math.sqrt(f1 / g);
    }
}
