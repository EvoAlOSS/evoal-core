package de.evoal.optimisation.cma_es.main;

import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.ecore.info.BoundaryExtractor.Bound;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Extracted;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.cma_es.main.distribution.BoundTransform;
import de.evoal.optimisation.cma_es.main.distribution.ConfiguredStrategyParameters;
import de.evoal.optimisation.cma_es.main.distribution.StrategyParameters;

/**
 * Tests {@link CmaEsAlgorithm#parametersFor(int, int, Integer, boolean, ConfiguredStrategyParameters)},
 *   the parameters that CMA-ES derives for the population size of every run of a restart
 *   strategy, and {@link CmaEsAlgorithm#boundsOf}, the bounds of its transformation.
 */
public class CmaEsAlgorithmTest {
    private static final int DIMENSION = 2;

    /**
     * The population sizes of the first run and of five restarts of IPOP at n = 2 with the
     *   default population size 6 and the factor 2. The schedule itself is tested by
     *   {@code RestartScheduleTest} and {@code MaximumRestartsTest}.
     */
    private static final List<Integer> IPOP_SIZES = List.of(6, 12, 24, 48, 96, 192);

    @Nested
    @DisplayName("given n = 2, the population sizes of IPOP and a configured c_1 = 0.5")
    class ConfiguredC1 {
        private final ConfiguredStrategyParameters rates
                = new ConfiguredStrategyParameters(null, null, null, 0.5, null, null);

        @Test
        public void everyRestartHasValidParametersWithTheDiagonalModel() {
            for(final int lambda : IPOP_SIZES) {
                // when
                final StrategyParameters parameters = Assertions.assertDoesNotThrow(
                        () -> CmaEsAlgorithm.parametersFor(DIMENSION, lambda, null, true, rates),
                        "lambda = " + lambda);

                // then
                Assertions.assertEquals(0.5, parameters.c1(), "lambda = " + lambda);
                Assertions.assertTrue(parameters.c1() + parameters.cMu() <= 1.0, "lambda = " + lambda);
            }
        }

        @Test
        public void everyRestartHasValidParametersWithTheFullModel() {
            for(final int lambda : IPOP_SIZES) {
                // when
                final StrategyParameters parameters = Assertions.assertDoesNotThrow(
                        () -> CmaEsAlgorithm.parametersFor(DIMENSION, lambda, null, false, rates),
                        "lambda = " + lambda);

                // then
                Assertions.assertEquals(0.5, parameters.c1(), "lambda = " + lambda);
                Assertions.assertTrue(parameters.c1() + parameters.cMu() <= 1.0, "lambda = " + lambda);
            }
        }

        @Test
        public void theFirstPopulationSizeIsTheDefault() {
            // when
            final int defaultSize = StrategyParameters.defaultPopulationSize(DIMENSION);

            // then
            final int first = IPOP_SIZES.getFirst();
            Assertions.assertEquals(defaultSize, first);
        }
    }

    /**
     * @return A real feature with the given boundaries of its data description.
     */
    private static EAttribute featureWith(final Optional<Bound> lower, final Optional<Bound> upper) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName("x");
        feature.setEType(EcorePackage.Literals.EDOUBLE);
        FeatureBoundaries.annotate(feature, new Extracted(lower, upper));

        return feature;
    }

    private static BoundTransform boundsOf(final EAttribute feature) throws InitializationException {
        final List<EStructuralFeature> features = List.of(feature);

        return CmaEsAlgorithm.boundsOf(features, new FeatureBoundaries());
    }

    /**
     * @return The value of the single variable that the transformation maps the genotype to.
     */
    private static double transformed(final BoundTransform bounds, final double genotype) {
        final double[] phenotype = bounds.transform(new double[] {genotype});

        return phenotype[0];
    }

    @Nested
    @DisplayName("given the boundaries of a search feature")
    class Bounds {
        private final Optional<Bound> includedMinusFive = Optional.of(new Bound(-5.0, true));

        private final Optional<Bound> excludedMinusFive = Optional.of(new Bound(-5.0, false));

        @Test
        public void aFeatureWithoutBoundariesGivesTheIdentity() throws InitializationException {
            // when
            final BoundTransform bounds = boundsOf(featureWith(Optional.empty(), Optional.empty()));

            // then
            Assertions.assertTrue(bounds.isIdentity());
        }

        @Test
        public void aSideWithoutBoundaryStaysUnbounded() throws InitializationException {
            // given: the range of the type would map 1.75e308 into its quadratic part below Double.MAX_VALUE
            final BoundTransform bounds = boundsOf(featureWith(includedMinusFive, Optional.empty()));

            // when
            final double far = transformed(bounds, 1.75e308);

            // then
            Assertions.assertFalse(bounds.isIdentity());
            Assertions.assertEquals(1.75e308, far);
        }

        @Test
        public void anIncludedBoundIsReachedAtTheEndOfTheMargin() throws InitializationException {
            // given: the margin of -5 is 0.25
            final BoundTransform bounds = boundsOf(featureWith(includedMinusFive, Optional.empty()));

            // when
            final double atBound = transformed(bounds, -5.25);

            // then
            Assertions.assertEquals(-5.0, atBound);
        }

        @Test
        public void anExcludedBoundIsNeverReached() throws InitializationException {
            // given
            final BoundTransform bounds = boundsOf(featureWith(excludedMinusFive, Optional.empty()));

            // when
            final double atBound = transformed(bounds, -5.25);
            final double nearBound = transformed(bounds, -5.25 + 1.0e-8);
            final double belowBound = transformed(bounds, -5.25 - 1.0e-8);

            // then: the lowest valid value is the next double above -5
            Assertions.assertEquals(Math.nextUp(-5.0), atBound);
            Assertions.assertTrue(nearBound > -5.0, "value " + nearBound);
            Assertions.assertTrue(belowBound > -5.0, "value " + belowBound);
        }

        @Test
        public void aSingleValueFromACallStopsTheStartWithTheFeatureNamed() {
            // given: equal included bounds, as boundaries computed by a call give them. evoal-lang
            // cannot evaluate a call, so @RequiresProperInterval leaves such bounds to the run
            final EAttribute feature = featureWith(includedMinusFive, includedMinusFive);

            // when
            final Executable bounds = () -> boundsOf(feature);

            // then
            final InitializationException e = Assertions.assertThrows(InitializationException.class, bounds);
            Assertions.assertEquals("The bounds of the search features of CMA-ES cannot be used: The lower bound -5.0 "
                                    + "of 'x' must be below its upper bound -5.0.", e.getMessage());
        }
    }
}
