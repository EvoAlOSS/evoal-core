package de.evoal.optimisation.cma_es.main.restart;

import java.util.Optional;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * Restarts in two regimes, BIPOP-CMA-ES (DL type {@code 'bipop-restart'}; N. Hansen:
 *   Benchmarking a BI-population CMA-ES on the BBOB-2009 function testbed. GECCO 2009
 *   companion, pp. 2389-2396, doi 10.1145/1570256.1570333). The schedule is that of
 *   {@code cma.fmin(..., bipop=True)} of pycma 4.6.0, with the integer default population size
 *   lambda_def = 4 + floor(3 ln n) of Hansen's MATLAB code instead of pycma's real 4 + 3 ln n.
 *   lambda_def is the configured population size. With k the number of large restarts so far
 *   and f the factor:
 * <ul>
 *   <li>Both regimes count the candidates that their runs sampled, lambda per iteration, not
 *     the evaluations: with the evaluation strategy 'resampling', a candidate counts once. The
 *     first run has the population size lambda_def and counts for the small regime.</li>
 *   <li>A restart is small while the small regime has sampled fewer candidates than the large
 *     one (at least 1), otherwise it is large. So the first restart is always large.</li>
 *   <li>A large restart has the population size floor(lambda_def f^(k + 1)) and the initial step
 *     size sigma_0, as IPOP.</li>
 *   <li>A small restart draws two independent numbers v and u uniformly from [0, 1), in this
 *     order. It has the step size sigma_0 0.01^v, the population size
 *     max(2, floor(lambda_def (f^k)^(u^2))) and at most ceil(c / (2 lambda)) iterations, with c
 *     the candidates of the large regime so far and lambda its own population size.</li>
 *   <li>The strategy ends when the number of large restarts reaches 'maximum-restarts' and the
 *     last of them ended, so no small restarts follow it.</li>
 * </ul>
 * Hansen's code differs in two points: it counts the first run twice for the small regime, and
 *   it keeps doing small restarts after the last large one.
 */
@Dependent
@Named("de.evoal.optimisation.cma_es.optimisation.bipop-restart")
public class BipopRestart implements RestartStrategy {
    /**
     * The factor of the population size per large restart.
     */
    private double factor;

    @Inject
    private AttributeHelper helper;

    /**
     * The largest number of large restarts, {@link Integer#MAX_VALUE} for no limit.
     */
    private int maximumRestarts;

    /**
     * Creates a strategy that is configured by {@link #init(EObject)}.
     */
    public BipopRestart() {
    }

    /**
     * Creates a configured strategy, e.g., for tests.
     */
    BipopRestart(final double factor, final int maximumRestarts) {
        this.factor = factor;
        this.maximumRestarts = maximumRestarts;
    }

    @Override
    public RestartStrategy init(final EObject configuration) throws InitializationException {
        factor = helper.<Double>lookup(configuration, "population-factor");
        final EStructuralFeature maximum = configuration.eClass().getEStructuralFeature("maximum-restarts");
        maximumRestarts = maximum != null && configuration.eIsSet(maximum)
                ? helper.<Integer>lookup(configuration, "maximum-restarts")
                : Integer.MAX_VALUE;

        return this;
    }

    @Override
    public boolean restarts() {
        return true;
    }

    @Override
    public RestartSchedule schedule(final int defaultPopulationSize) {
        return new Schedule(defaultPopulationSize);
    }

    /**
     * The BIPOP schedule of one optimisation run.
     */
    private final class Schedule implements RestartSchedule {
        /**
         * The population size of the configuration.
         */
        private final int defaultPopulationSize;

        /**
         * The candidates of the runs of the large regime.
         */
        private long largeCandidates;

        /**
         * The regime of the current run.
         */
        private Regime regime = Regime.SMALL;

        /**
         * The number of runs so far, including the current one.
         */
        private int runs = 1;

        /**
         * The number of small restarts so far (the first run is not one).
         */
        private int smallRestarts;

        /**
         * The candidates of the runs of the small regime, including the first run.
         */
        private long smallCandidates;

        private Schedule(final int defaultPopulationSize) {
            this.defaultPopulationSize = defaultPopulationSize;
        }

        @Override
        public RunSetting first() {
            return new RunSetting(defaultPopulationSize, 1.0, Long.MAX_VALUE, Regime.SMALL);
        }

        @Override
        public Optional<RunSetting> next(final long candidates, final RandomGenerator random) {
            if(regime == Regime.SMALL) {
                smallCandidates += candidates;
            } else {
                largeCandidates += candidates;
            }

            final int notSmall = runs - smallRestarts;
            if(notSmall > maximumRestarts) {
                return Optional.empty();
            }

            ++runs;
            final boolean small = smallCandidates < Math.max(1, largeCandidates);
            if(small) {
                ++smallRestarts;
                regime = Regime.SMALL;

                return Optional.of(smallRun(random));
            }

            regime = Regime.LARGE;
            final double multiplier = EvoalMath.pow(factor, runs - 1 - smallRestarts);
            final int populationSize = (int) (defaultPopulationSize * multiplier);

            return Optional.of(new RunSetting(populationSize, 1.0, Long.MAX_VALUE, regime));
        }

        private RunSetting smallRun(final RandomGenerator random) {
            final double stepSizeExponent = random.nextDouble();
            final double stepSizeFactor = EvoalMath.pow(0.01, stepSizeExponent);

            final double multiplier = EvoalMath.pow(factor, runs - 1 - smallRestarts);
            final double populationExponent = random.nextDouble();
            final double scale = EvoalMath.pow(multiplier, populationExponent * populationExponent);
            final int populationSize = Math.max(2, (int) (defaultPopulationSize * scale));
            // pycma ends the run when the iteration count reaches the (real) limit
            final double limit = 0.5 * largeCandidates / populationSize;
            final long maximumIterations = Math.max(1L, (long) Math.ceil(limit));

            return new RunSetting(populationSize, stepSizeFactor, maximumIterations, regime);
        }
    }
}
