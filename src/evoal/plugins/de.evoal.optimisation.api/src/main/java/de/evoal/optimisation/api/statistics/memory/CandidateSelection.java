package de.evoal.optimisation.api.statistics.memory;

import lombok.NonNull;

import org.eclipse.emf.ecore.EEnumLiteral;

/**
 * The candidates of a run that {@code 'model-xmi'} writes and the {@link MemoryModelReader}
 *   reads, the literals of the DL enum {@code 'model-candidates'}.
 */
public enum CandidateSelection {
    /**
     * The members of all ranks of every iteration.
     */
    ALL,

    /**
     * The members of the first rank of the last iteration.
     */
    BEST_OF_LAST_ITERATION,

    /**
     * The members of the first rank of every iteration.
     */
    BEST_PER_ITERATION,

    /**
     * The best candidate so far, in the iterations in which its id changes.
     */
    BEST_SO_FAR;

    /**
     * @param literal A literal of {@code 'model-candidates'}.
     * @return The selection that the literal stands for.
     * @throws IllegalArgumentException if the enum has no such literal.
     */
    public static CandidateSelection of(final @NonNull EEnumLiteral literal) {
        final String name = literal.getName();

        return switch(name) {
            case "all" -> ALL;
            case "best-of-last-iteration" -> BEST_OF_LAST_ITERATION;
            case "best-per-iteration" -> BEST_PER_ITERATION;
            case "best-so-far" -> BEST_SO_FAR;
            default -> throw new IllegalArgumentException("Unknown 'model-candidates' literal '" + name + "'.");
        };
    }
}
