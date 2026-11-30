package de.evoal.pipeline.impl.components.benchmarks;

import java.util.ArrayList;
import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The common part of the ZDT benchmarks (E. Zitzler, K. Deb, L. Thiele: Comparison of
 *   multiobjective evolutionary algorithms: empirical results. Evolutionary Computation 8(2),
 *   2000, pp. 173-195) with two objectives, both minimised, for n variables x_1, ..., x_n
 *   in [0, 1]:
 * <ul>
 *   <li>f_1 = x_1,</li>
 *   <li>g = 1 + 9 / (n - 1) * (x_2 + ... + x_n),</li>
 *   <li>f_2 = g * h(f_1, g), where each benchmark defines h.</li>
 * </ul>
 * The Pareto-optimal front is f_2 = h(f_1, 1) for f_1 in [0, 1] (all x_i = 0 for i >= 2).
 *   The reads are x_1, ..., x_n in their order, the writes f_1 and f_2.
 */
abstract class ZdtBenchmark extends PipelineComponentImpl {
    /**
     * The name of the benchmark in error messages, e.g. {@code ZDT1}.
     */
    private final String name;

    /**
     * @param name The name of the benchmark in error messages, e.g. {@code ZDT1}.
     */
    protected ZdtBenchmark(final String name) {
        this.name = name;
    }

    /**
     * @throws IllegalStateException if the benchmark reads fewer than two variables or does
     *   not write exactly two values.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        final List<EStructuralFeature> reads = new ArrayList<>();
        getReads().forEach(reads::add);
        final List<EStructuralFeature> writes = new ArrayList<>();
        getWrites().forEach(writes::add);

        if(reads.size() < 2 || writes.size() != 2) {
            throw new IllegalStateException(name + " reads at least two variables and writes two values, but it reads "
                                            + reads.size() + " and writes " + writes.size() + ".");
        }

        final double f1 = obj.eGetAsDouble(reads.getFirst());

        double sum = 0.0;
        for(int i = 1; i < reads.size(); ++i) {
            sum += obj.eGetAsDouble(reads.get(i));
        }
        final double g = 1.0 + 9.0 * sum / (reads.size() - 1);
        final double f2 = g * h(f1, g);

        obj.eSet(writes.get(0), f1);
        obj.eSet(writes.get(1), f2);
        return obj;
    }

    /**
     * @param f1 The first objective.
     * @param g The value of g.
     * @return The factor h of the second objective, f_2 = g * h.
     */
    protected abstract double h(double f1, double g);
}
