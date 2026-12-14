package de.evoal.optimisation.main.checks;

import java.util.Optional;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.models.ModelCandidates;

/**
 * Base class of the checks that limit one number per model ({@code 'maximum-size'},
 *   {@code 'maximum-depth'}): every model is measured and compared with the limit.
 */
abstract class ModelLimitCheck extends AbstractModelCheck {
    /**
     * The limit.
     */
    private long limit;

    /**
     * Creates a check that is configured by {@link #init(EObject)}.
     */
    ModelLimitCheck() {
    }

    /**
     * Creates a configured check, e.g., for tests.
     *
     * @param reaction The reaction to a failed candidate.
     * @param maximumAttempts The maximum number of attempts of {@code resample} or {@code repair}.
     * @param limit The limit.
     * @param fallback The reaction if the repair fails.
     * @param models The models of the search space.
     * @param randomService The source of the random numbers of the repair.
     * @throws InitializationException if the configuration cannot be used.
     */
    ModelLimitCheck(final CheckReaction reaction,
                    final int maximumAttempts,
                    final long limit,
                    final CheckReaction fallback,
                    final ModelCandidates models,
                    final RandomService randomService) throws InitializationException {
        super(reaction, maximumAttempts, models, randomService);
        this.limit = limit;
        setUp(fallback);
    }

    @Override
    final void configureLimits(final EObject configuration, final AttributeHelper attributes) {
        final String attribute = limitAttribute();
        final Integer configured = attributes.lookup(configuration, attribute);
        limit = configured;
    }

    /**
     * @return The description of a measure for reports, e.g. "25 objects".
     */
    abstract String describe(long measure);

    @Override
    final Optional<String> excessOf(final EObject root) {
        final long measure = measure(root);
        if(measure <= limit) {
            return Optional.empty();
        }

        final String description = describe(measure);

        return Optional.of("has " + description + ", the limit is " + limit);
    }

    /**
     * @return The name of the attribute with the limit, e.g. {@code size}.
     */
    abstract String limitAttribute();

    /**
     * @return The measure of the model that is limited, e.g. its size.
     */
    abstract long measure(EObject root);

    @Override
    final boolean repairModel(final EObject root, final ModelTypes types, final ModelBuilder minimal) {
        return repairModel(root, limit, types, minimal);
    }

    /**
     * Repairs a model that exceeds the limit, in place.
     *
     * @return Whether the model fits the limit afterwards.
     */
    abstract boolean repairModel(EObject root, long limit, ModelTypes types, ModelBuilder minimal);
}
