package de.evoal.optimisation.cma_es.main;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.slf4j.LoggerFactory;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.cma_es.main.distribution.BoundTransform;
import de.evoal.optimisation.cma_es.main.distribution.CovarianceModel;
import de.evoal.optimisation.cma_es.main.distribution.Distribution;
import de.evoal.optimisation.cma_es.main.distribution.StrategyParameters;
import de.evoal.optimisation.cma_es.main.restart.RestartSchedule;
import de.evoal.optimisation.cma_es.main.restart.RunSetting;

/**
 * Tests the state of CMA-ES in one optimisation run: the genotypes of the samples, the means of
 *   the CMA-ES runs and the mapping of an initial mean into the bounds.
 */
public class CmaEsRunTest {
    /**
     * The population size of every CMA-ES run.
     */
    private static final int POPULATION_SIZE = 6;

    /**
     * The bounds of both search variables, [-5, 5].
     */
    private final BoundTransform bounds = new BoundTransform(List.of("x", "y"), new double[] {-5.0, -5.0},
                                                             new double[] {5.0, 5.0});

    /**
     * The initial means the distribution factory got, in their order.
     */
    private final List<double[]> createdMeans = new ArrayList<>();

    private final Space space;

    private final EStructuralFeature x;

    private final EStructuralFeature y;

    public CmaEsRunTest() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);
        x = realFeature(eClass, "x");
        y = realFeature(eClass, "y");
        space = new Space(eClass);
    }

    private TypedEObject candidate(final double xValue, final double yValue) {
        final TypedEObject candidate = space.newEObject();
        candidate.eSet(x, xValue);
        candidate.eSet(y, yValue);

        return candidate;
    }

    /**
     * The distribution factory of the CMA-ES runs: it keeps the initial mean.
     */
    private Distribution create(final RunSetting setting, final double[] initialMean) {
        createdMeans.add(initialMean);
        final StrategyParameters parameters = StrategyParameters.defaults(2, setting.populationSize(), 3);
        final CovarianceModel covariance = CovarianceModel.full(2, 1);

        return new Distribution(parameters, covariance, initialMean, 1.0);
    }

    private static EAttribute realFeature(final EClass eClass, final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(feature);

        return feature;
    }

    /**
     * @return A CMA-ES run whose means are the given candidates and that restarts as often as
     *   it is asked to.
     */
    private CmaEsRun runWith(final TypedEObject... means) {
        final RandomGenerator random = new SplittableRandom(1);

        return new CmaEsRun(this::create, bounds, space, List.of(means).iterator(), new EndlessSchedule(),
                            lambda -> Long.MAX_VALUE, random, random);
    }

    private double[] valuesOf(final TypedEObject candidate) {
        return new double[] {candidate.eGetAsDouble(x), candidate.eGetAsDouble(y)};
    }

    @Nested
    @DisplayName("given a CMA-ES run that sampled a candidate")
    class SampledCandidate {
        private final CmaEsRun run = runWith(candidate(4.9, 0.0));

        private final TypedEObject sampled = run.sample();

        @Test
        public void theSampledInputGivesTheGenotypeThatTheBoundsMapToIt() {
            // when
            final double[] genotype = run.genotypeOf(sampled);

            // then
            Assertions.assertArrayEquals(valuesOf(sampled), bounds.transform(genotype));
        }

        @Test
        public void aSurvivorWithTheSameInputGetsTheSameGenotype() {
            // when
            final double[] first = run.genotypeOf(sampled);
            final double[] second = run.genotypeOf(sampled);

            // then
            Assertions.assertArrayEquals(first, second);
            Assertions.assertNotSame(first, second);
        }

        @Test
        public void anInputThatWasNotSampledHasNoGenotype() {
            // given
            final TypedEObject copy = candidate(sampled.eGetAsDouble(x), sampled.eGetAsDouble(y));

            // when
            final Executable lookup = () -> run.genotypeOf(copy);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, lookup);
            Assertions.assertEquals("CMA-ES has no genotype for a candidate it did not sample in CMA-ES run 0.",
                                    e.getMessage());
        }
    }

    @Nested
    @DisplayName("given two candidates of the 'initialisation' within the bounds")
    class TwoMeans {
        private final CmaEsRun run = runWith(candidate(1.0, 2.0), candidate(-1.0, -2.0));

        @Test
        public void aRestartTakesTheNextMean() {
            // when
            final boolean restarted = run.restart();

            // then
            Assertions.assertTrue(restarted);
            Assertions.assertEquals(1, run.restartNumber());
            Assertions.assertArrayEquals(new double[] {1.0, 2.0}, createdMeans.get(0));
            Assertions.assertArrayEquals(new double[] {-1.0, -2.0}, createdMeans.get(1));
        }

        @Test
        public void aThirdRunFindsNoFurtherMean() {
            // given
            run.restart();

            // when
            final Executable restart = run::restart;

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, restart);
            Assertions.assertEquals("The 'initialisation' has no further candidate for the mean of CMA-ES run 2.",
                                    e.getMessage());
        }
    }

    @Nested
    @DisplayName("given initial means outside the bounds")
    class MeansOutside {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private final Logger logger = (Logger) LoggerFactory.getLogger(CmaEsRun.class);

        private Level levelBefore;

        @BeforeEach
        public void captureWarnings() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);
        }

        @AfterEach
        public void releaseWarnings() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        @Test
        public void theMeanIsMappedIntoTheBoundsByTheTransformation() {
            // when: 7 lies 1.75 beyond u + a_u = 5.25 and is mirrored to 3.5
            runWith(candidate(7.0, 0.0));

            // then
            Assertions.assertArrayEquals(new double[] {3.5, 0.0}, createdMeans.getFirst());
        }

        @Test
        public void everyCmaEsRunWithSuchAMeanWarnsOnce() {
            // given
            final CmaEsRun run = runWith(candidate(7.0, -6.0), candidate(1.0, 1.0), candidate(0.0, 9.0));

            // when
            run.restart();
            run.restart();

            // then
            final List<String> warnings = appender.list.stream()
                                                       .map(ILoggingEvent::getFormattedMessage)
                                                       .toList();
            final List<String> expected = List.of(
                    "The initial mean of CMA-ES run 0 lies outside the bounds of [x, y]: the bound transformation maps "
                    + "it into them.",
                    "The initial mean of CMA-ES run 2 lies outside the bounds of [y]: the bound transformation maps it "
                    + "into them.");
            Assertions.assertEquals(expected, warnings);
        }
    }

    /**
     * A schedule that restarts without end with the same population size.
     */
    private static final class EndlessSchedule implements RestartSchedule {
        @Override
        public RunSetting first() {
            return RunSetting.of(POPULATION_SIZE);
        }

        @Override
        public Optional<RunSetting> next(final long candidates, final RandomGenerator random) {
            final RunSetting setting = RunSetting.of(POPULATION_SIZE);

            return Optional.of(setting);
        }
    }
}
