package de.evoal.optimisation.main.checks;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.ValueDrawer;
import de.evoal.optimisation.api.checks.AbstractCandidateCheck;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.checks.Repair;
import de.evoal.optimisation.api.models.ModelCandidates;
import de.evoal.optimisation.api.run.Candidate;

/**
 * Base class of the checks that limit the models of the candidates ({@code 'maximum-size'},
 *   {@code 'maximum-depth'}, {@code 'maximum-nesting'}): every model of a new candidate is tested on
 *   its own. The reaction {@code repair} uses the minimal-subtree repair of
 *   {@link de.evoal.optimisation.api.builder.LimitRepairs}, and the attribute values of the new
 *   objects are drawn from the named stream of the check.
 */
abstract class AbstractModelCheck extends AbstractCandidateCheck {
    /**
     * The name of the repair strategy, recorded in the memory model.
     */
    static final String REPAIR_NAME = "minimal-subtree-repair";

    /**
     * The end of the name of the random stream of the repair.
     */
    private static final String REPAIR_STREAM = "/repair";

    @Inject
    private AttributeHelper helper;

    /**
     * The features that hold the models.
     */
    private List<EReference> modelFeatures;

    /**
     * The models of the search space and their tables.
     */
    @Inject
    private ModelCandidates models;

    @Inject
    private RandomService randomService;

    /**
     * The repair with its fallback, {@code null} for the other reactions.
     */
    private Repair repair;

    /**
     * The name of the random stream of the repair: the check's name, its configuration path
     *   ({@link RandomService#streamName}) and {@code /repair}.
     */
    private String repairStream;

    /**
     * Creates a check that is configured by {@link #init(EObject)}.
     */
    AbstractModelCheck() {
    }

    /**
     * Creates a configured check, e.g., for tests. The subclass sets its limits and calls
     *   {@link #setUp(CheckReaction)}.
     *
     * @param reaction The reaction to a failed candidate.
     * @param maximumAttempts The maximum number of attempts of {@code resample} or {@code repair}.
     * @param models The models of the search space.
     * @param randomService The source of the random numbers of the repair.
     */
    AbstractModelCheck(final CheckReaction reaction,
                       final int maximumAttempts,
                       final ModelCandidates models,
                       final RandomService randomService) {
        super(reaction, maximumAttempts);
        this.models = models;
        this.randomService = randomService;
        this.repairStream = componentName() + REPAIR_STREAM;
    }

    /**
     * Checks that the limits fit the models of the search space.
     *
     * @param searchSpaceModels The models of the search space.
     * @throws InitializationException if the limits cannot be used.
     */
    void checkLimits(final ModelCandidates searchSpaceModels) throws InitializationException {
    }

    @Override
    public final CheckPoint checkPoint() {
        return CheckPoint.NEW_CANDIDATES;
    }

    /**
     * @return The CDI name of the check.
     */
    private String componentName() {
        return "de.evoal.optimisation.core." + name();
    }

    @Override
    protected final void configure(final EObject configuration) throws InitializationException {
        configureLimits(configuration, helper);

        final EEnumLiteral fallback = helper.lookup(configuration, "repair-fallback");
        final String component = componentName();
        final String checkStream = RandomService.streamName(component, configuration);
        repairStream = checkStream + REPAIR_STREAM;

        final CheckReaction fallbackReaction = CheckReaction.of(fallback);
        setUp(fallbackReaction);
    }

    /**
     * Reads the limits of the check.
     *
     * @param configuration The configuration of the check.
     * @param attributes Reads the attributes.
     */
    abstract void configureLimits(EObject configuration, AttributeHelper attributes);

    /**
     * @return How the model exceeds the limits, e.g. "has 25 objects, the limit is 20", empty if it
     *   keeps them.
     */
    abstract Optional<String> excessOf(EObject root);

    @Override
    public Optional<Repair> repair() {
        return Optional.ofNullable(repair);
    }

    /**
     * @return A copy of the candidate whose models are repaired as far as possible.
     */
    private TypedEObject repairCandidate(final TypedEObject input) {
        final TypedEObject copy = new TypedEObject(input);
        final ModelTypes types = models.types();
        final RandomGenerator randomness = randomService.random(repairStream);
        final ValueDrawer values = models.values();
        final ModelBuilder minimal = ModelBuilder.minimal(types, values, randomness);

        for(final EReference feature : modelFeatures) {
            final EObject root = (EObject) copy.eGet(feature);
            final boolean exceedsLimits = root != null && excessOf(root).isPresent();
            if(exceedsLimits) {
                repairModel(root, types, minimal);
            }
        }

        return copy;
    }

    /**
     * Repairs a model that exceeds the limits, in place.
     *
     * @return Whether the model keeps the limits afterwards.
     */
    abstract boolean repairModel(EObject root, ModelTypes types, ModelBuilder minimal);

    /**
     * Checks the configuration and creates the repair. The limits are set.
     *
     * @param fallback The reaction if the repair fails.
     * @throws InitializationException if the configuration cannot be used.
     */
    final void setUp(final CheckReaction fallback) throws InitializationException {
        modelFeatures = models.modelFeatures();
        final String checkName = name();
        if(modelFeatures.isEmpty()) {
            throw new InitializationException("The '" + checkName + "' limits models, but the search space has no"
                                              + " structured data.");
        }
        if(fallback == CheckReaction.REPAIR) {
            throw new InitializationException("The 'repair-fallback' of the '" + checkName + "' cannot be 'repair'.");
        }
        checkLimits(models);

        if(reaction() == CheckReaction.REPAIR) {
            repair = new Repair(REPAIR_NAME, this::repairCandidate, fallback);
        }
    }

    @Override
    public final Set<CheckReaction> supportedReactions() {
        return EnumSet.allOf(CheckReaction.class);
    }

    @Override
    public final Optional<String> test(final Candidate candidate) {
        for(final EReference feature : modelFeatures) {
            final EObject root = (EObject) candidate.input().eGet(feature);
            if(root == null) {
                continue;
            }

            final Optional<String> excess = excessOf(root);
            if(excess.isPresent()) {
                final String featureName = feature.getName();
                final String message = "the model '" + featureName + "' " + excess.get();

                return Optional.of(message);
            }
        }

        return Optional.empty();
    }
}
