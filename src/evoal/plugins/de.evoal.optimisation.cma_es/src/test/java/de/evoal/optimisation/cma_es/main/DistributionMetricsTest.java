package de.evoal.optimisation.cma_es.main;

import java.util.List;

import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.LinkageGroup;
import de.evoal.optimisation.api.execution.ExecutionRecorder;

import de.evoal.optimisation.cma_es.main.distribution.BoundTransform;
import de.evoal.optimisation.cma_es.main.distribution.CovarianceModel;
import de.evoal.optimisation.cma_es.main.distribution.Distribution;
import de.evoal.optimisation.cma_es.main.distribution.StrategyParameters;

/**
 * Tests {@link DistributionMetrics}, the metrics of the distribution of CMA-ES, with three
 *   features x in [-5, 5], y and z without bounds and the covariance matrix
 *   C = ((1, 0.5, 0), (0.5, 1, 0), (0, 0, 0.5)), so rho_xy = 0.5 and the other correlations
 *   are 0.
 */
public class DistributionMetricsTest {
    private static final double TOLERANCE = 1.0e-15;

    private final EStructuralFeature x = feature("x");

    private final EStructuralFeature y = feature("y");

    private final EStructuralFeature z = feature("z");

    /**
     * @return The bounds [-5, 5] of x, y and z without bounds.
     */
    private static BoundTransform bounds() {
        final List<String> names = List.of("x", "y", "z");
        final double infinity = Double.POSITIVE_INFINITY;
        final double[] lower = {-5.0, -infinity, -infinity};
        final double[] upper = {5.0, infinity, infinity};

        return new BoundTransform(names, lower, upper);
    }

    /**
     * @return The metrics of an iteration with the distribution of the given genotype mean.
     */
    private EMap<String, Number> contribute(final List<LinkageGroup> groups, final double[] mean) {
        final DistributionMetrics metrics = new DistributionMetrics();
        final ExecutionRecorder recorder = new ExecutionRecorder();
        final BoundTransform bounds = bounds();
        final List<EStructuralFeature> features = features();
        metrics.define(recorder, features, groups, true, bounds);

        final Distribution distribution = distribution(mean);
        metrics.show(distribution, 0);

        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        metrics.contributeTo(iteration);

        return iteration.getMetrics();
    }

    /**
     * @return The distribution with C as in the class comment and the given mean.
     */
    private static Distribution distribution(final double[] mean) {
        final CovarianceModel covariance = CovarianceModel.full(3, 1);
        final double[] path = {1.0, 1.0, 0.0};
        final double[][] noSteps = new double[0][];
        final double[] noWeights = new double[0];
        covariance.update(0.5, path, 0.5, noSteps, noWeights);

        final StrategyParameters parameters = StrategyParameters.defaults(3, 6, 3);

        return new Distribution(parameters, covariance, mean, 1.0);
    }

    private static EStructuralFeature feature(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);

        return attribute;
    }

    private List<EStructuralFeature> features() {
        return List.of(x, y, z);
    }

    @Nested
    @DisplayName("given a building block of all features")
    class BlockOfAll {
        @Test
        public void itRecordsTheCorrelationsWithinButNothingBetween() {
            // given
            final List<EStructuralFeature> all = features();
            final BuildingBlock block = new BuildingBlock(1, all);
            final List<LinkageGroup> groups = List.of(block);
            final double[] mean = {0.0, 0.0, 0.0};

            // when
            final EMap<String, Number> metrics = contribute(groups, mean);

            // then
            final Number within = metrics.get("learned-within-building-block-1");
            Assertions.assertEquals(0.5 / 3.0, within.doubleValue(), TOLERANCE);
            Assertions.assertFalse(metrics.containsKey("learned-between-building-block-1"));
        }
    }

    @Nested
    @DisplayName("given a mean that the bounds mirror in x")
    class MirroredMean {
        private final Correlation correlation = new Correlation(1, x, y, 0.8, null, null, CorrelationKind.LINEAR);

        @Test
        public void theCorrelationsOfXTurnTheirSign() {
            // given
            final List<LinkageGroup> groups = List.of(correlation);
            final double[] mean = {6.0, 0.0, 0.0};

            // when
            final EMap<String, Number> metrics = contribute(groups, mean);

            // then
            final Number learned = metrics.get("learned-correlation-1");
            final Number pair = metrics.get("correlation-x-y");
            final Number other = metrics.get("correlation-y-z");
            final Number meanOfX = metrics.get("mean-x");
            Assertions.assertEquals(-0.5, learned.doubleValue(), TOLERANCE);
            Assertions.assertEquals(-0.5, pair.doubleValue(), TOLERANCE);
            Assertions.assertEquals(0.0, other.doubleValue(), TOLERANCE);
            Assertions.assertEquals(4.5, meanOfX.doubleValue(), TOLERANCE);
        }

        @Test
        public void withinTheBoundsTheCorrelationsKeepTheirSign() {
            // given
            final List<LinkageGroup> groups = List.of(correlation);
            final double[] mean = {1.0, 0.0, 0.0};

            // when
            final EMap<String, Number> metrics = contribute(groups, mean);

            // then
            final Number learned = metrics.get("learned-correlation-1");
            Assertions.assertEquals(0.5, learned.doubleValue(), TOLERANCE);
        }
    }
}
