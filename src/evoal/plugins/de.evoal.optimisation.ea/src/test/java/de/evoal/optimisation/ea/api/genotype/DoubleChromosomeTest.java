package de.evoal.optimisation.ea.api.genotype;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.ea.Candidates;

/**
 * The boundary handling of the real chromosome.
 */
class DoubleChromosomeTest {
    private final EAttribute x = Candidates.real("x");

    private final EAttribute y = Candidates.real("y");

    private final double[] lower = {-1.0, -1.0};

    private final double[] upper = {1.0, 1.0};

    private final DoubleChromosome chromosome = new DoubleChromosome(List.of(x, y), lower, upper);

    @Nested
    @DisplayName("given genes outside the boundaries")
    class HandleBoundaries {
        @Test
        public void aNaNGeneStopsWithItsFeatureNamed() {
            // given
            final RealGenes genes = new RealGenes(new double[] {0.5, Double.NaN}, lower, upper);

            // when
            final BoundaryHandling handling = BoundaryHandling.STICK;
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> chromosome.handleBoundaries(genes,
                                                                                                             handling));

            // then
            Assertions.assertEquals("The gene of the feature 'y' is NaN, so it cannot be brought into the boundaries "
                                    + "of the feature.",
                                    error.getMessage());
        }

        @Test
        public void anInfiniteGeneGoesToTheNearestBoundary() {
            // given
            final RealGenes genes = new RealGenes(new double[] {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY},
                                                  lower, upper);

            // when
            chromosome.handleBoundaries(genes, BoundaryHandling.WRAP);

            // then
            Assertions.assertEquals(1.0, genes.get(0));
            Assertions.assertEquals(-1.0, genes.get(1));
        }
    }
}
