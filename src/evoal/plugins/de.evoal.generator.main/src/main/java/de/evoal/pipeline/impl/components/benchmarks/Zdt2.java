package de.evoal.pipeline.impl.components.benchmarks;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The benchmark ZDT2 (DL type {@code zdt2}), a {@link ZdtBenchmark} with
 *   h = 1 - (f_1 / g)^2:
 * <ul>
 *   <li>f_1 = x_1,</li>
 *   <li>g = 1 + 9 / (n - 1) * (x_2 + ... + x_n),</li>
 *   <li>f_2 = g * (1 - (f_1 / g)^2).</li>
 * </ul>
 * The Pareto-optimal front is f_2 = 1 - f_1^2 for f_1 in [0, 1] (all x_i = 0 for i >= 2),
 *   which is not convex: a weighted sum of f_1 and f_2 only finds its two end points.
 */
@Dependent
@Named("de.evoal.pipeline.benchmarks.zdt2")
public class Zdt2 extends ZdtBenchmark {
    /**
     * Creates the benchmark.
     */
    public Zdt2() {
        super(BenchmarkCounts.ZDT2);
    }

    @Override
    protected double h(final double f1, final double g) {
        final double ratio = f1 / g;

        return 1.0 - ratio * ratio;
    }
}
