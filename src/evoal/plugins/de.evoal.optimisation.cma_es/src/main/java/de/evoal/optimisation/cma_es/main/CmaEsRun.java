package de.evoal.optimisation.cma_es.main;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntToLongFunction;
import java.util.random.RandomGenerator;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.random.Gaussian;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.cma_es.main.distribution.BoundTransform;
import de.evoal.optimisation.cma_es.main.distribution.Distribution;
import de.evoal.optimisation.cma_es.main.distribution.RunHistory;
import de.evoal.optimisation.cma_es.main.restart.RestartSchedule;
import de.evoal.optimisation.cma_es.main.restart.RunSetting;

/**
 * The state of CMA-ES in one optimisation run: the distribution of the current CMA-ES run
 *   (since the start or the last restart), its history, the restart schedule, and the
 *   genotypes of the candidates sampled last.
 */
@Slf4j
final class CmaEsRun {
    /**
     * The bounds of the search variables.
     */
    private final BoundTransform bounds;

    /**
     * The candidates the current CMA-ES run sampled.
     */
    private long candidates;

    /**
     * The distribution of the current CMA-ES run.
     */
    private Distribution distribution;

    /**
     * Creates the distribution of a CMA-ES run.
     */
    private final DistributionFactory factory;

    /**
     * The iteration limit of a CMA-ES run by its population size ('maximum-iterations' of
     *   'cma-es-termination'), {@link Long#MAX_VALUE} for no limit.
     */
    private final IntToLongFunction iterationLimit;

    /**
     * The genotypes of the candidates sampled last, by their input; the survivors of a
     *   candidate share its input.
     */
    private Map<TypedEObject, double[]> genotypes = new IdentityHashMap<>();

    /**
     * The function values of the current CMA-ES run.
     */
    private RunHistory history = new RunHistory();

    /**
     * The initial step size of the current CMA-ES run.
     */
    private double initialStepSize;

    /**
     * The candidates of the 'initialisation' that become the initial means.
     */
    private final Iterator<TypedEObject> means;

    /**
     * The number of the current CMA-ES run, 0 for the first one.
     */
    private int restart;

    /**
     * The random numbers of the restart strategy.
     */
    private final RandomGenerator restartRandom;

    /**
     * The random numbers of the samples.
     */
    private final RandomGenerator samplingRandom;

    /**
     * The restart schedule of the optimisation run.
     */
    private final RestartSchedule schedule;

    /**
     * The search space; its features are the variables of the distribution, in their order.
     */
    private final Space searchSpace;

    /**
     * The setting of the current CMA-ES run.
     */
    private RunSetting setting;

    CmaEsRun(final DistributionFactory factory, final BoundTransform bounds, final Space searchSpace,
             final Iterator<TypedEObject> means, final RestartSchedule schedule, final IntToLongFunction iterationLimit,
             final RandomGenerator samplingRandom, final RandomGenerator restartRandom) {
        this.factory = factory;
        this.iterationLimit = iterationLimit;
        this.bounds = bounds;
        this.searchSpace = searchSpace;
        this.means = means;
        this.schedule = schedule;
        this.samplingRandom = samplingRandom;
        this.restartRandom = restartRandom;

        start(schedule.first());
    }

    /**
     * Counts the candidates that an iteration of the current CMA-ES run sampled. BIPOP compares
     *   its regimes by them.
     */
    void countCandidates(final int count) {
        candidates += count;
    }

    /**
     * @return The distribution of the current CMA-ES run.
     */
    Distribution distribution() {
        return distribution;
    }

    /**
     * @param input A candidate sampled last, or one of its survivors.
     * @return Its genotype, the point of the distribution.
     * @throws IllegalStateException if the distribution did not sample the candidate. This
     *   cannot happen: every candidate of the population comes from {@link #sample()}, also a
     *   warned or resampled one, and CMA-ES rejects the check reactions that replace or repair a
     *   candidate at its start. The genotypes are forgotten only before the next sampling.
     */
    double[] genotypeOf(final TypedEObject input) {
        final double[] genotype = genotypes.get(input);
        if(genotype == null) {
            throw new IllegalStateException("CMA-ES has no genotype for a candidate it did not sample in CMA-ES run "
                                            + restart + ".");
        }

        return genotype.clone();
    }

    /**
     * @param input A candidate sampled last.
     * @return Its genotype if the bounds changed it, otherwise empty.
     */
    Optional<List<Double>> transformedGenotypeOf(final TypedEObject input) {
        final double[] genotype = genotypes.get(input);
        final double[] phenotype = valuesOf(input);
        if(genotype == null || Arrays.equals(genotype, phenotype)) {
            return Optional.empty();
        }

        return Optional.of(Arrays.stream(genotype)
                                 .boxed()
                                 .toList());
    }

    /**
     * @return The function values of the current CMA-ES run.
     */
    RunHistory history() {
        return history;
    }

    /**
     * @return The initial step size of the current CMA-ES run.
     */
    double initialStepSize() {
        return initialStepSize;
    }

    /**
     * Starts the next CMA-ES run of the restart schedule.
     *
     * @return Whether the schedule restarts.
     */
    boolean restart() {
        final Optional<RunSetting> next = schedule.next(candidates, restartRandom);
        if(next.isEmpty()) {
            return false;
        }

        ++restart;
        start(next.get());

        return true;
    }

    /**
     * @return The number of the current CMA-ES run, 0 for the first one.
     */
    int restartNumber() {
        return restart;
    }

    /**
     * Samples a new candidate from the distribution and keeps its genotype.
     *
     * @return The phenotype, the point within the bounds.
     */
    TypedEObject sample() {
        final int dimension = searchSpace.size();
        final double[] standardNormal = new double[dimension];
        for(int i = 0; i < dimension; ++i) {
            standardNormal[i] = Gaussian.next(samplingRandom);
        }

        final double[] genotype = distribution.sample(standardNormal);
        final double[] phenotype = bounds.transform(genotype);
        final TypedEObject input = toInput(phenotype);
        genotypes.put(input, genotype);

        return input;
    }

    /**
     * @return The setting of the current CMA-ES run.
     */
    RunSetting setting() {
        return setting;
    }

    /**
     * Forgets the genotypes of the candidates sampled before; called before a new population
     *   is sampled.
     */
    void startSampling() {
        genotypes = new IdentityHashMap<>();
    }

    private void start(final RunSetting runSetting) {
        if(!means.hasNext()) {
            throw new IllegalStateException("The 'initialisation' has no further candidate for the mean of CMA-ES run "
                                            + restart + ".");
        }

        final TypedEObject candidate = means.next();
        final double[] initialMean = initialMeanOf(candidate);
        final long limit = iterationLimit.applyAsLong(runSetting.populationSize());
        setting = runSetting.limitedTo(limit);
        distribution = factory.create(setting, initialMean);
        initialStepSize = distribution.stepSize();
        history = new RunHistory();
        candidates = 0;
    }

    /**
     * @param candidate The candidate of the 'initialisation' for the mean of the current CMA-ES
     *   run.
     * @return Its genotype. A value outside its bounds, e.g. of 'specify-candidates', is mapped
     *   into them by the bound transformation first, with one warning per CMA-ES run that names
     *   the features.
     */
    private double[] initialMeanOf(final TypedEObject candidate) {
        final double[] values = valuesOf(candidate);
        final List<String> outside = bounds.namesOutside(values);
        if(!outside.isEmpty()) {
            log.warn("The initial mean of CMA-ES run {} lies outside the bounds of {}: the bound transformation maps "
                     + "it into them.", restart, outside);
        }

        final double[] within = bounds.intoBounds(values);

        return bounds.inverse(within);
    }

    /**
     * @return The candidate with the given values of the search features.
     */
    private TypedEObject toInput(final double[] values) {
        final TypedEObject input = searchSpace.newEObject();
        int i = 0;
        for(final EStructuralFeature feature : searchSpace) {
            input.eSet(feature, values[i]);
            ++i;
        }

        return input;
    }

    private double[] valuesOf(final TypedEObject input) {
        final double[] values = new double[searchSpace.size()];
        int i = 0;
        for(final EStructuralFeature feature : searchSpace) {
            values[i] = input.eGetAsDouble(feature);
            ++i;
        }

        return values;
    }

    /**
     * Creates the distribution of a CMA-ES run from its setting and its initial mean.
     */
    @FunctionalInterface
    interface DistributionFactory {
        Distribution create(RunSetting setting, double[] initialMean);
    }
}
