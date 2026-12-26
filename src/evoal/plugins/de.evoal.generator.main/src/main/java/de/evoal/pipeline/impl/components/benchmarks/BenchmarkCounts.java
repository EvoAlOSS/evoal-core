package de.evoal.pipeline.impl.components.benchmarks;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.PipelineComponent;

/**
 * The numbers of data that a benchmark of EvoAl reads and writes. evoal-lang reports other numbers before the run
 *   with the same message ({@code checks/types/benchmarks.ts}), so {@link #check} only guards steps built in Java.
 *
 * @param name The name of the DL type, e.g. {@code rosenbrock}.
 * @param reads The number of read data, the smallest one if {@code moreReads}.
 * @param moreReads Whether the benchmark may read more than {@code reads} data.
 * @param writes The number of written data.
 */
record BenchmarkCounts(String name, int reads, boolean moreReads, int writes) {
    static final BenchmarkCounts ACKLEY = new BenchmarkCounts("ackley", 1, true, 1);

    static final BenchmarkCounts FORRESTER = new BenchmarkCounts("forrester", 1, false, 1);

    static final BenchmarkCounts RASTRIGIN = new BenchmarkCounts("rastrigin", 1, true, 1);

    static final BenchmarkCounts ROSENBROCK = new BenchmarkCounts("rosenbrock", 2, true, 1);

    static final BenchmarkCounts WEIGHTED_SPHERE = new BenchmarkCounts("weighted-sphere", 1, true, 1);

    static final BenchmarkCounts ZDT1 = new BenchmarkCounts("zdt1", 2, true, 2);

    static final BenchmarkCounts ZDT2 = new BenchmarkCounts("zdt2", 2, true, 2);

    /**
     * @throws InitializationException if the benchmark reads or writes other numbers of data.
     */
    void check(final PipelineComponent benchmark) throws InitializationException {
        final int actualReads = benchmark.getReads().size();
        final int actualWrites = benchmark.getWrites().size();
        final boolean readsFit = moreReads ? actualReads >= reads : actualReads == reads;
        if(!readsFit || actualWrites != writes) {
            final String least = moreReads ? "at least " : "";
            throw new InitializationException("'" + name + "' reads " + least + reads + " data and writes " + writes
                                              + " data, but it reads " + actualReads + " and writes " + actualWrites
                                              + ".");
        }
    }
}
