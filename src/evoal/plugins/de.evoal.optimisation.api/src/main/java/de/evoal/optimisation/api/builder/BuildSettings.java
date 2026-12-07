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
 */
public record BuildSettings(@NonNull TreeMethod method, long maximumSize, Double optionalProbability,
                            @NonNull SubtypeWeights weights) {
    /**
     * The size limit of a builder without {@code 'maximum-size'}.
     */
    public static final long NO_SIZE_LIMIT = Long.MAX_VALUE / 4;

    /**
     * Settings without weights: the classes are chosen uniformly.
     *
     * @param method The method that gives every candidate its shape and depth limit.
     * @param maximumSize The largest number of objects of a model, {@link #NO_SIZE_LIMIT} for none.
     * @param optionalProbability The probability that an optional feature gets a value.
     */
    public BuildSettings(final @NonNull TreeMethod method, final long maximumSize, final Double optionalProbability) {
        this(method, maximumSize, optionalProbability, SubtypeWeights.NONE);
    }
}
