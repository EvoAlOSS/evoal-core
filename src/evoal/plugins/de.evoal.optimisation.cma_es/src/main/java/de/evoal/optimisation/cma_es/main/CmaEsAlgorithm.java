package de.evoal.optimisation.cma_es.main;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.core.utils.FQNProvider;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.correlations.LinkageGroup;
import de.evoal.optimisation.api.correlations.ProblemCorrelations;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.run.Population;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.Step;
import de.evoal.optimisation.api.steps.Template;
import de.evoal.optimisation.api.steps.TemplateAlgorithm;

import de.evoal.optimisation.cma_es.main.distribution.BoundTransform;
import de.evoal.optimisation.cma_es.main.distribution.ConfiguredStrategyParameters;
import de.evoal.optimisation.cma_es.main.distribution.CovarianceModel;
import de.evoal.optimisation.cma_es.main.distribution.Distribution;
import de.evoal.optimisation.cma_es.main.distribution.StrategyParameters;
import de.evoal.optimisation.cma_es.main.distribution.TerminationCriteria;
import de.evoal.optimisation.cma_es.main.restart.RestartStrategy;
import de.evoal.optimisation.cma_es.main.restart.RunSetting;
import de.evoal.optimisation.cma_es.main.termination.IterationLimit;

/**
 * The covariance matrix adaptation evolution strategy (DL type {@code 'cma-es'}), a
 *   (mu/mu_w, lambda)-CMA-ES as a template of steps.
 * <p>
 * Initialisation (iteration 0):
 * <ol>
 *   <li>ParameterAdjustment: set up the distribution with the first candidate of the
 *     'initialisation' as its mean, the initial step size and C = I,</li>
 *   <li>Adaption: sample lambda candidates from N(m, sigma^2 C), mapped into the bounds,</li>
 *   <li>Check: the checks of new candidates, if any are configured,</li>
 *   <li>FitnessCalculation: evaluate them,</li>
 *   <li>Acceptance: they become the population (comma selection).</li>
 * </ol>
 * Every iteration:
 * <ol>
 *   <li>Selection: the mu best members,</li>
 *   <li>ParameterAdjustment: update the mean, the evolution paths, the covariance matrix and
 *     the step size,</li>
 *   <li>ParameterAdjustment: if a termination criterion of CMA-ES holds, restart with the
 *     next distribution of the restart strategy (the next candidate of the 'initialisation'
 *     as mean), or end the search,</li>
 *   <li>Adaption, Check, FitnessCalculation and Acceptance as in the initialisation.</li>
 * </ol>
 * Only real search features of at least cardinal scale with more than one value and a single
 *   fitness component are supported, which the DL requires. The candidate checks of new
 *   candidates may warn or resample. Replacing or repairing a candidate would bias the update,
 *   since it is not a sample of the distribution.
 */
@Dependent
@Named("de.evoal.optimisation.cma_es.optimisation.cma-es")
@Slf4j
public class CmaEsAlgorithm extends TemplateAlgorithm {
    /**
     * The DL type of the diagonal covariance model.
     */
    private static final String DIAGONAL = "de.evoal.optimisation.cma_es.optimisation.diagonal-covariance";

    /**
     * The DL type of the full covariance model.
     */
    private static final String FULL = "de.evoal.optimisation.cma_es.optimisation.full-covariance";

    private static final FQNProvider NAMES = new FQNProvider();

    /**
     * The CDI name of the algorithm, the start of the names of its random streams.
     */
    private static final String STREAM = "de.evoal.optimisation.cma_es.optimisation.cma-es";

    /**
     * The bounds of the search features.
     */
    private BoundTransform bounds;

    /**
     * The configured strategy parameters.
     */
    private ConfiguredStrategyParameters configuredParameters = ConfiguredStrategyParameters.DEFAULTS;

    /**
     * Whether the covariance matrix is diagonal.
     */
    private boolean diagonal;

    @Inject
    private Evaluator evaluator;

    @Inject
    private FeatureBoundaries featureBoundaries;

    @Inject
    private AttributeHelper helper;

    /**
     * The initial step size sigma_0.
     */
    private double initialStepSize;

    @Inject
    private DistributionMetrics metrics;

    /**
     * The configured number of parents, {@code null} for the default.
     */
    private Integer parentNumber;

    /**
     * The population size of the configuration, lambda_default.
     */
    private int populationSize;

    @Inject
    private ProblemCorrelations problemCorrelations;

    @Inject @Named("initial")
    private InitialCandidatesProvider provider;

    @Inject
    private RandomService randomService;

    @Inject
    private ExecutionRecorder recorder;

    /**
     * The restart strategy.
     */
    private RestartStrategy restartStrategy;

    @Inject @Named("search-space")
    private Space searchSpace;

    /**
     * The name of the random streams of this instance ({@link RandomService#streamName}),
     *   followed by {@code /sampling} or {@code /restart}.
     */
    private String streamName = STREAM;

    /**
     * The termination criteria of CMA-ES.
     */
    private TerminationCriteria termination;

    /**
     * The iteration limit of every CMA-ES run ('maximum-iterations'), {@code null} for none.
     */
    private IterationLimit iterationLimit;

    /**
     * @param features The search features.
     * @param boundaries The boundaries of the features.
     * @return The bound transformation into the valid values of the search features: a declared
     *   side gives the smallest or the largest valid value ({@code lowest()}, {@code highest()}),
     *   so an excluded bound is never reached. A side without declaration stays infinite: the
     *   range of the type that {@link FeatureBoundaries#get} gives it does not count.
     * @throws InitializationException if a feature has a single valid value, which the guard of
     *   {@link BoundTransform#BoundTransform} finds. The message names the feature. evoal-lang
     *   rejects such bounds before the run ({@code @RequiresProperInterval}), apart from
     *   boundaries computed by a call, which it cannot evaluate.
     */
    static BoundTransform boundsOf(final List<EStructuralFeature> features, final FeatureBoundaries boundaries)
            throws InitializationException {
        final List<String> names = features.stream()
                                           .map(EStructuralFeature::getName)
                                           .toList();
        final double[] lower = new double[features.size()];
        final double[] upper = new double[features.size()];
        for(int i = 0; i < features.size(); ++i) {
            final EStructuralFeature feature = features.get(i);
            final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
            lower[i] = FeatureBoundaries.hasLower(feature) ? bounds.lowest() : Double.NEGATIVE_INFINITY;
            upper[i] = FeatureBoundaries.hasUpper(feature) ? bounds.highest() : Double.POSITIVE_INFINITY;
        }

        try {
            return new BoundTransform(names, lower, upper);
        } catch(final IllegalArgumentException e) {
            final String reason = e.getMessage();

            throw new InitializationException("The bounds of the search features of CMA-ES cannot be used: "
                                              + reason, e);
        }
    }

    /**
     * @return The check points: new candidates, before their evaluation.
     */
    @Override
    protected Set<CheckPoint> checkPoints() {
        return Set.of(CheckPoint.NEW_CANDIDATES);
    }

    @Override
    protected void configure(final EObject configuration) throws InitializationException {
        // real search variables of at least cardinal scale with more than one value: checked when
        // the configuration is loaded (@RequiresRepresentation, @RequiresScale and
        // @RequiresProperInterval of 'cma-es')
        final List<EStructuralFeature> features = new ArrayList<>(searchSpace);

        streamName = RandomService.streamName(STREAM, configuration);
        initialStepSize = helper.<Double>lookup(configuration, "initial-step-size");
        final Integer configuredPopulationSize = optional(configuration, "population-size");
        populationSize = configuredPopulationSize == null ? StrategyParameters.defaultPopulationSize(features.size())
                                                          : configuredPopulationSize;
        parentNumber = optional(configuration, "parent-number");
        diagonal = isDiagonal(helper.lookup(configuration, "covariance-model"));
        configuredParameters = readStrategyParameters(optional(configuration, "strategy-parameters"));
        termination = readTermination(helper.lookup(configuration, "termination"));
        final EObject restartConfiguration = helper.lookup(configuration, "restart-strategy");
        restartStrategy = BeanFactory.createComponent(RestartStrategy.class, restartConfiguration);
        bounds = boundsOf(features, featureBoundaries);

        try {
            final StrategyParameters parameters = parametersFor(populationSize);
            log.info("CMA-ES with {} ({} covariance matrix).", parameters, diagonal ? "diagonal" : "full");
        } catch(final IllegalArgumentException e) {
            throw new InitializationException("The parameters of CMA-ES cannot be used: " + e.getMessage(), e);
        }

        defineRecords(configuration, features);
    }

    /**
     * Defines the iteration metrics of the distribution and the properties of the candidates.
     */
    private void defineRecords(final EObject configuration, final List<EStructuralFeature> features) {
        final boolean allPairs = helper.<Boolean>lookup(configuration, "record-all-correlations");
        final List<LinkageGroup> groups = diagonal ? List.of() : problemCorrelations.correlations().linkageGroups();
        metrics.define(recorder, features, groups, allPairs && !diagonal, bounds);

        if(!bounds.isIdentity()) {
            recorder.defineProperty(SampleDistribution.GENOTYPE, PropertyScope.INDIVIDUAL, PropertyValueType.REAL, true,
                                    "The point of the distribution of CMA-ES that the bounds transformed into the "
                                    + "candidate; set only if it differs from the candidate.");
        }

        if(restartStrategy.restarts()) {
            recorder.defineProperty(SampleDistribution.RESTART, PropertyScope.INDIVIDUAL, PropertyValueType.INTEGER,
                                    false,
                                    "The number of the CMA-ES run whose distribution sampled the candidate, 0 before "
                                    + "the first restart.");
        }
    }

    /**
     * @return The distribution of a CMA-ES run.
     */
    private Distribution distributionFor(final RunSetting setting, final double[] initialMean) {
        final StrategyParameters parameters = parametersFor(setting.populationSize());
        final int dimension = parameters.dimension();
        final CovarianceModel covariance = diagonal ? CovarianceModel.diagonal(dimension)
                                                    : CovarianceModel.full(dimension, decompositionGap(parameters));

        return new Distribution(parameters, covariance, initialMean, initialStepSize * setting.stepSizeFactor());
    }

    /**
     * @return max(1, floor(1 / (10 n (c_1 + c_mu)))), appendix B.2 of the tutorial.
     */
    private static int decompositionGap(final StrategyParameters parameters) {
        final double rates = parameters.c1() + parameters.cMu();
        final double gap = 1.0 / (10.0 * parameters.dimension() * rates);

        return Math.max(1, (int) Math.floor(gap));
    }

    private static boolean isDiagonal(final EObject covarianceModel) throws InitializationException {
        final String name = NAMES.get(covarianceModel);
        if(DIAGONAL.equals(name)) {
            return true;
        }
        if(FULL.equals(name)) {
            return false;
        }

        throw new InitializationException("Unknown covariance model '" + name + "'.");
    }

    private <T> T optional(final EObject configuration, final String name) {
        final EStructuralFeature feature = configuration.eClass().getEStructuralFeature(name);
        if(feature == null || !configuration.eIsSet(feature)) {
            return null;
        }

        return helper.lookup(configuration, name);
    }

    /**
     * @return The parameters of the run with the population size lambda, see
     *   {@link #parametersFor(int, int, Integer, boolean, ConfiguredStrategyParameters)}. The
     *   configured number of parents applies to the configured population size only.
     * @throws IllegalArgumentException if the parameters do not fit.
     */
    private StrategyParameters parametersFor(final int lambda) {
        final int dimension = searchSpace.size();
        final Integer configuredParents = lambda == populationSize ? parentNumber : null;

        return parametersFor(dimension, lambda, configuredParents, diagonal, configuredParameters);
    }

    /**
     * @param dimension The number n of search variables.
     * @param lambda The population size of the run, the configured one or that of a restart.
     * @param configuredParents The configured number of parents, {@code null} for the default
     *   floor(lambda / 2), at least 1.
     * @param diagonal Whether the covariance matrix is diagonal (sep-CMA-ES).
     * @param configured The configured strategy parameters.
     * @return The parameters for the population size: the configured strategy parameters and
     *   the defaults of the tutorial derived from them, those of sep-CMA-ES for the diagonal
     *   model.
     *   Every run of a restart strategy derives them in the same way.
     * @throws IllegalArgumentException if the parameters do not fit.
     */
    static StrategyParameters parametersFor(final int dimension,
                                            final int lambda,
                                            final Integer configuredParents,
                                            final boolean diagonal,
                                            final ConfiguredStrategyParameters configured) {
        final int parents = Math.max(1, configuredParents != null ? configuredParents : lambda / 2);

        return diagonal ? StrategyParameters.separableDefaults(dimension, lambda, parents, configured)
                        : StrategyParameters.defaults(dimension, lambda, parents, configured);
    }

    /**
     * @return The reactions that keep the candidates samples of the distribution: warn and
     *   resample.
     */
    @Override
    protected Set<CheckReaction> reactions() {
        return EnumSet.of(CheckReaction.WARN, CheckReaction.RESAMPLE);
    }

    /**
     * @param configuration The {@code 'strategy-parameters'}, {@code null} if not configured.
     * @return The configured strategy parameters.
     */
    private ConfiguredStrategyParameters readStrategyParameters(final EObject configuration) {
        if(configuration == null) {
            return ConfiguredStrategyParameters.DEFAULTS;
        }

        return new ConfiguredStrategyParameters(optional(configuration, "c-sigma"),
                                                optional(configuration, "d-sigma"),
                                                optional(configuration, "c-c"),
                                                optional(configuration, "c-1"),
                                                optional(configuration, "c-mu"),
                                                optional(configuration, "c-m"));
    }

    /**
     * @param runPopulationSize The population size lambda of a CMA-ES run.
     * @return The largest number of iterations of the run by 'maximum-iterations', or
     *   {@link Long#MAX_VALUE} without a limit.
     */
    private long iterationLimitFor(final int runPopulationSize) {
        if(iterationLimit == null) {
            return Long.MAX_VALUE;
        }

        return iterationLimit.iterations(searchSpace.size(), runPopulationSize);
    }

    private TerminationCriteria readTermination(final EObject configuration) {
        final EObject limit = optional(configuration, "maximum-iterations");
        iterationLimit = limit == null ? null : BeanFactory.createComponent(IterationLimit.class, limit);

        return new TerminationCriteria(helper.<Double>lookup(configuration, "tol-fun"),
                                       helper.<Double>lookup(configuration, "tol-x"),
                                       helper.<Double>lookup(configuration, "tol-x-up"),
                                       helper.<Double>lookup(configuration, "condition-cov"),
                                       helper.<Boolean>lookup(configuration, "condition-cov-check"),
                                       helper.<Boolean>lookup(configuration, "no-effect-axis"),
                                       helper.<Boolean>lookup(configuration, "no-effect-coord"),
                                       helper.<Boolean>lookup(configuration, "equal-fun-values"),
                                       helper.<Boolean>lookup(configuration, "stagnation"));
    }

    /**
     * @return {@code true}: a failed candidate is sampled again from the distribution.
     */
    @Override
    protected boolean resamples() {
        return true;
    }

    @Override
    protected Template template() {
        final SampleDistribution sampling = new SampleDistribution(restartStrategy.restarts(), !bounds.isIdentity());
        final List<Step> checks = newCandidateChecks(sampling);
        final List<Step> initialisation = new ArrayList<>();
        initialisation.add(new SetUpDistribution(this::newRun));
        initialisation.add(sampling);
        initialisation.addAll(checks);
        initialisation.add(new EvaluateCandidates(evaluator));
        initialisation.add(new AcceptSamples());

        final List<Step> iteration = new ArrayList<>();
        iteration.add(new SelectParents());
        iteration.add(new UpdateDistribution());
        iteration.add(new CheckTermination(termination, restartStrategy.restarts()));
        iteration.add(sampling);
        iteration.addAll(checks);
        iteration.add(new EvaluateCandidates(evaluator));
        iteration.add(new AcceptSamples());

        return new CmaEsTemplate(initialisation, iteration);
    }

    private CmaEsRun newRun() {
        final Iterator<TypedEObject> means = provider.create().iterator();

        return new CmaEsRun(this::distributionFor,
                            bounds,
                            searchSpace,
                            means,
                            restartStrategy.schedule(populationSize),
                            this::iterationLimitFor,
                            randomService.random(streamName + "/sampling"),
                            randomService.random(streamName + "/restart"));
    }

    /**
     * The template of CMA-ES; it shows the distribution of every population to the metrics.
     */
    private final class CmaEsTemplate extends Template {
        private CmaEsTemplate(final List<Step> initialisation, final List<Step> iteration) {
            super(initialisation, iteration);
        }

        @Override
        public Population population() {
            state().strategy(SetUpDistribution.RUN)
                   .ifPresent(run -> metrics.show(run.distribution(), run.restartNumber()));

            return super.population();
        }
    }
}
