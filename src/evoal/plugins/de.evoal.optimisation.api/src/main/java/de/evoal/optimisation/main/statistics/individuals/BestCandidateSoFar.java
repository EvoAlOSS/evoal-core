package de.evoal.optimisation.main.statistics.individuals;

import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.statistics.writer.AbstractCandidateStatisticsWriter;

/**
 * Writes the best individual found up to and including every iteration (the
 *   iteration's {@code bestSoFar}) to {@code best-candidate-so-far.csv} (DL type
 *   {@code best-candidate-so-far}). Iterations without {@code bestSoFar} are left out.
 *   The columns are described in the DL type.
 */
@Named("de.evoal.optimisation.core.best-candidate-so-far")
@Dependent
public class BestCandidateSoFar extends AbstractCandidateStatisticsWriter {
    /**
     * Creates the writer of the best individual so far.
     */
    public BestCandidateSoFar() {
        super(BestCandidateSoFar::bestSoFarOf, "best-candidate-so-far");
    }

    /**
     * @return The best individual so far of the iteration, empty if it has none.
     */
    private static Stream<Individual> bestSoFarOf(final Iteration iteration) {
        final Individual bestSoFar = iteration.getBestSoFar();

        return Stream.ofNullable(bestSoFar);
    }
}
