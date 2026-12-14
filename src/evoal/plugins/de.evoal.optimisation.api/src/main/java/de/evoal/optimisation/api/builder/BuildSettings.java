package de.evoal.optimisation.api.builder;

import lombok.NonNull;

/**
 * The settings of the random builder of model candidates (a {@code 'tree-method'}, e.g. the
 *   {@code method} of {@code 'random-population'}).
 *
 * @param method The method that gives every candidate its shape and depth limit.
 * @param maximumSize The largest number of objects of a model, {@link #NO_SIZE_LIMIT} for none.
 * @param optionalProbability The probability that an optional feature gets a value,
 *   {@code null} if it was not given (allowed only for models without optional features).
 * @param weights The weights of the classes when a concrete class is chosen
 *   ({@code 'subtype-weights'}).
 * @param nestingLimits The limits for the nesting of the types ({@code 'nesting-limits'}).
 */
public record BuildSettings(@NonNull TreeMethod method, long maximumSize, Double optionalProbability,
                            @NonNull SubtypeWeights weights, @NonNull NestingLimits nestingLimits) {
    /**
     * The size limit of a builder without {@code 'maximum-size'}.
     */
    public static final long NO_SIZE_LIMIT = Long.MAX_VALUE / 4;

    /**
     * Settings without weights and nesting limits: the classes are chosen uniformly.
     *
     * @param method The method that gives every candidate its shape and depth limit.
     * @param maximumSize The largest number of objects of a model, {@link #NO_SIZE_LIMIT} for none.
     * @param optionalProbability The probability that an optional feature gets a value.
     */
    public BuildSettings(final @NonNull TreeMethod method, final long maximumSize, final Double optionalProbability) {
        this(method, maximumSize, optionalProbability, SubtypeWeights.NONE);
    }

    /**
     * Settings without nesting limits.
     *
     * @param method The method that gives every candidate its shape and depth limit.
     * @param maximumSize The largest number of objects of a model, {@link #NO_SIZE_LIMIT} for none.
     * @param optionalProbability The probability that an optional feature gets a value.
     * @param weights The weights of the classes when a concrete class is chosen.
     */
    public BuildSettings(final @NonNull TreeMethod method, final long maximumSize, final Double optionalProbability,
                         final @NonNull SubtypeWeights weights) {
        this(method, maximumSize, optionalProbability, weights, NestingLimits.NONE);
    }

    /**
     * @param types The tables of the models, without weights and nesting limits.
     * @return The tables that a builder with these settings uses for the root of a model: first
     *   without the classes the weights exclude, then under the nesting limits.
     */
    public ModelTypes tablesOf(final @NonNull ModelTypes types) {
        final int largestDepthLimit = method.largestDepthLimit();

        return types.withWeights(weights)
                    .withNestingLimits(nestingLimits, largestDepthLimit);
    }
}
