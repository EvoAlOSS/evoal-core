package de.evoal.surrogate.knn;

import java.util.Arrays;
import java.util.stream.Collectors;

import lombok.Getter;
import lombok.NonNull;

/**
 * The rules of the DL type {@code 'tie-breaking'} that decide how the training rows tied at the
 *   distance of the k-th nearest row count. Without ties, all rules give the mean of the k
 *   nearest rows. Two rows are tied when their squared distances differ by at most
 *   {@link KNNFunction#TIE_TOLERANCE} times the larger one.
 */
public enum TieBreaking {
    /**
     * Stone's tie breaking (Stone 1977, formula (3) of Devroye et al. 1994): the rows nearer than
     *   the k-th distance get the weight 1/k each, and the rows at the k-th distance share the
     *   remaining weight equally, so more than k rows may count.
     */
    STONE("de.evoal.surrogate.knn.ml.stone"),

    /**
     * Every row within the k-th distance enters the unweighted mean. The rule is not from the
     *   regression literature: R's {@code class::knn} includes every candidate tied for the k-th
     *   nearest vector in its classification vote.
     */
    ALL_TIED("de.evoal.surrogate.knn.ml.all-tied"),

    /**
     * Tie breaking by indices (Devroye 1981, Devroye et al. 1994): the rows at the k-th distance
     *   that come first in the training data fill the remaining places, so exactly k rows count.
     *   Cover (1968, p. 50) also gives a tie to the lowest index, for one neighbour. Devroye et
     *   al. (1994, p. 1373) say that the rule has undesirable properties. Their example is an
     *   input that always has the same value: the first row then has too much influence, which
     *   makes the estimate very unstable. Apart from that, the prediction depends on the order of
     *   the training rows, which is random after a shuffled resampling.
     */
    BY_INDICES("de.evoal.surrogate.knn.ml.by-indices"),

    /**
     * Tie breaking by randomisation, after Devroye et al. 1994: every training row i has a
     *   uniform number Z_i in [0, 1] and the query has the number z. Among the rows at the k-th
     *   distance, the rows with the smaller |Z_i - z| fill the remaining places, so exactly k
     *   rows count. The numbers are drawn once at training ({@link TieNumbers}). Unlike
     *   Devroye et al., who draw a new z for every query, one z serves all queries, so the rule
     *   equals a fixed random order of the tied rows.
     */
    RANDOMISATION("de.evoal.surrogate.knn.ml.randomisation");

    /**
     * The fully-qualified name of the DL type of the rule, as the model file stores it.
     */
    @Getter
    private final String dlType;

    TieBreaking(final String dlType) {
        this.dlType = dlType;
    }

    /**
     * @param dlType The fully-qualified name of a DL subtype of {@code 'tie-breaking'}.
     * @return The rule of the DL type.
     * @throws IllegalArgumentException if the DL type is no rule of this module.
     */
    public static TieBreaking fromDlType(final @NonNull String dlType) {
        return Arrays.stream(values())
                     .filter(rule -> rule.dlType.equals(dlType))
                     .findFirst()
                     .orElseThrow(() -> unknown(dlType));
    }

    private static IllegalArgumentException unknown(final String dlType) {
        final String known = Arrays.stream(values())
                                   .map(TieBreaking::getDlType)
                                   .collect(Collectors.joining(", "));

        return new IllegalArgumentException("The tie-breaking '" + dlType + "' of the kNN model is unknown. Known are "
                                            + known + ".");
    }
}
