package de.evoal.surrogate.knn;

import java.util.Arrays;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import lombok.Getter;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;

/**
 * k-nearest-neighbour regression. For an input, the function finds the k training rows nearest
 *   to it (Euclidean distance on the inputs) and predicts each output as the mean of their
 *   outputs, with the rows tied at the k-th distance counted by the {@link TieBreaking} rule.
 *   Two rows are tied when their squared distances differ by at most {@link #TIE_TOLERANCE}
 *   times the larger one.
 *   All outputs are predicted from the same neighbours. If k is at least the number of training
 *   rows, every prediction is the mean of all rows.
 * <p>
 * The training rows are the complete pairs of the supplier, so a row with a missing value in any
 *   input or output is left out for all outputs.
 */
@Slf4j
public class KNNFunction extends ModelFunction {
    /**
     * The training pairs, as the model file stores them.
     */
    @Getter
    private final EObjectPairStreamSupplier trainingDataSupplier;

    /**
     * The number of neighbours.
     */
    @Getter
    private final int k;

    /**
     * The relative tolerance of a tie: the squared distances a and b of two rows are tied when
     *   |a - b| is at most this tolerance times the larger one. It absorbs the rounding of the
     *   distances, so that rows on a decimal grid at the same distance count as tied.
     */
    public static final double TIE_TOLERANCE = 1e-12;

    /**
     * The rule for the rows tied at the k-th distance.
     */
    @Getter
    private final TieBreaking tieBreaking;

    /**
     * The numbers of the tie breaking by randomisation, {@code null} for the other rules.
     */
    private final TieNumbers tieNumbers;

    private final List<EStructuralFeature> inputFeatures;
    private final List<EStructuralFeature> outputFeatures;

    /**
     * The inputs of the training rows, one array per row in the order of {@link #inputFeatures}.
     */
    private final double[][] inputs;

    /**
     * The outputs of the training rows, one array per row in the order of {@link #outputFeatures}.
     */
    private final double[][] outputs;

    /**
     * Creates the function from the complete training pairs of {@code data}.
     *
     * @param input The input space of the model.
     * @param output The output space of the model.
     * @param data The training pairs.
     * @param k The number of neighbours, at least 1.
     * @param tieBreaking The rule for the rows tied at the k-th distance, not
     *   {@link TieBreaking#RANDOMISATION}, which needs its numbers.
     * @throws IllegalArgumentException if k is below 1 or the rule is
     *   {@link TieBreaking#RANDOMISATION}.
     */
    public KNNFunction(final @NonNull Space input,
                       final @NonNull Space output,
                       final @NonNull EObjectPairStreamSupplier data,
                       final int k,
                       final @NonNull TieBreaking tieBreaking) {
        this(input, output, data, k, tieBreaking, null);
    }

    /**
     * Creates the function from the complete training pairs of {@code data}.
     *
     * @param input The input space of the model.
     * @param output The output space of the model.
     * @param data The training pairs.
     * @param k The number of neighbours, at least 1.
     * @param tieBreaking The rule for the rows tied at the k-th distance.
     * @param tieNumbers The numbers of the tie breaking by randomisation, one per complete
     *   training row. Required for {@link TieBreaking#RANDOMISATION}, {@code null} for the
     *   other rules.
     * @throws IllegalArgumentException if k is below 1, or the numbers are missing, not
     *   needed or do not match the number of complete training rows.
     */
    public KNNFunction(final @NonNull Space input,
                       final @NonNull Space output,
                       final @NonNull EObjectPairStreamSupplier data,
                       final int k,
                       final @NonNull TieBreaking tieBreaking,
                       final TieNumbers tieNumbers) {
        super("de.evoal.surrogate.knn.ml.knn", input, output);

        if(k < 1) {
            throw new IllegalArgumentException("The kNN model needs k >= 1, but k is " + k + ".");
        }

        this.inputFeatures = input.stream().toList();
        this.outputFeatures = output.stream().toList();
        this.trainingDataSupplier = data;
        this.k = k;
        this.tieBreaking = tieBreaking;

        final List<EObjectPair> pairs = data.get().toList();
        this.inputs = pairs.stream()
                           .map(pair -> valuesOf(pair.getFirst(), inputFeatures))
                           .toArray(double[][]::new);
        this.outputs = pairs.stream()
                            .map(pair -> valuesOf(pair.getSecond(), outputFeatures))
                            .toArray(double[][]::new);

        this.tieNumbers = checkedTieNumbers(tieBreaking, tieNumbers, inputs.length);

        final String rule = tieBreaking.getDlType();
        log.info("kNN model with k = {} and the tie-breaking '{}' on {} training rows.", k, rule, inputs.length);
    }

    private static TieNumbers checkedTieNumbers(final TieBreaking tieBreaking, final TieNumbers tieNumbers,
                                                final int rows) {
        final String randomisation = TieBreaking.RANDOMISATION.getDlType();
        if(tieBreaking != TieBreaking.RANDOMISATION) {
            if(tieNumbers != null) {
                final String rule = tieBreaking.getDlType();
                throw new IllegalArgumentException("Only the tie breaking '" + randomisation
                                                   + "' uses numbers, but the kNN model uses '" + rule + "'.");
            }
            return null;
        }

        if(tieNumbers == null) {
            throw new IllegalArgumentException("The tie breaking '" + randomisation
                                               + "' of the kNN model needs one number per training row, but has none.");
        }
        final int numbers = tieNumbers.rows().length;
        if(numbers != rows) {
            throw new IllegalArgumentException("The tie breaking '" + randomisation + "' of the kNN model has "
                                               + numbers + " numbers for " + rows + " complete training rows.");
        }

        return tieNumbers;
    }

    /**
     * @return The numbers of the tie breaking by randomisation, empty for the other rules.
     */
    public Optional<TieNumbers> getTieNumbers() {
        return Optional.ofNullable(tieNumbers);
    }

    /**
     * @return The number of complete training rows.
     */
    public int getNumberOfRows() {
        return inputs.length;
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if an input is not a finite number.
     * @throws IllegalStateException if the model has no training row.
     */
    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        if(inputs.length == 0) {
            final String outputs = names(outputFeatures);
            throw new IllegalStateException("The kNN model has no complete training row for the outputs "
                                            + outputs + ".");
        }

        final double[] prediction = predict(finiteInputsOf(input));
        for(int j = 0; j < outputFeatures.size(); ++j) {
            output.eSet(outputFeatures.get(j), prediction[j]);
        }
    }

    /**
     * @param x The input values in the order of the input features.
     * @return The prediction per output feature.
     */
    private double[] predict(final double[] x) {
        final double[] distances = new double[inputs.length];
        for(int i = 0; i < inputs.length; ++i) {
            distances[i] = squaredDistance(x, inputs[i]);
        }

        final int neighbours = Math.min(k, distances.length);
        final double kthDistance = kthDistance(distances, neighbours);
        final IntPredicate isTied = i -> tied(distances[i], kthDistance);
        final IntPredicate isInside = i -> distances[i] < kthDistance && !isTied.test(i);

        return switch(tieBreaking) {
            case BY_INDICES, RANDOMISATION -> meanOf(selected(distances, isInside, isTied, neighbours));
            case ALL_TIED -> meanOf(rowsWhere(isInside.or(isTied)));
            case STONE -> stone(isInside, isTied, neighbours);
        };
    }

    /**
     * @param a A squared distance.
     * @param b Another squared distance.
     * @return Whether the distances are tied: |a - b| is at most {@link #TIE_TOLERANCE} times the
     *   larger one.
     */
    static boolean tied(final double a, final double b) {
        final double larger = Math.max(a, b);

        return Math.abs(a - b) <= TIE_TOLERANCE * larger;
    }

    /**
     * Finds the k-th smallest distance with a bounded priority queue in O(n log k).
     *
     * @param neighbours min(k, n).
     * @return The k-th smallest of the distances.
     */
    private static double kthDistance(final double[] distances, final int neighbours) {
        final PriorityQueue<Double> largestFirst = new PriorityQueue<>(neighbours, Comparator.reverseOrder());
        for(final double distance : distances) {
            if(largestFirst.size() < neighbours) {
                largestFirst.add(distance);
            } else if(distance < largestFirst.peek()) {
                largestFirst.poll();
                largestFirst.add(distance);
            }
        }

        return largestFirst.peek();
    }

    /**
     * The rows of the tie breaking by indices and by randomisation: every row inside the k-th
     *   distance, and the remaining places filled with the tied rows in the order of
     *   {@link #tiedFirst()}.
     *
     * @return The selected rows, nearer first, so that the mean adds them in the same order as
     *   a plain sort by distance.
     */
    private IntStream selected(final double[] distances, final IntPredicate isInside, final IntPredicate isTied,
                               final int neighbours) {
        final int[] inside = rowsWhere(isInside).toArray();
        final IntStream tied = rowsWhere(isTied).boxed()
                                                .sorted(tiedFirst())
                                                .limit(neighbours - inside.length)
                                                .mapToInt(Integer::intValue);
        final Comparator<Integer> nearerFirst = Comparator.comparingDouble(i -> distances[i]);

        return IntStream.concat(Arrays.stream(inside), tied)
                        .boxed()
                        .sorted(nearerFirst.thenComparingInt(i -> i))
                        .mapToInt(Integer::intValue);
    }

    /**
     * @return The order among the tied rows: the tie breaking by randomisation puts the smaller
     *   |Z_i - z| first. Remaining ties go to the earlier row.
     */
    private Comparator<Integer> tiedFirst() {
        final Comparator<Integer> byIndex = Comparator.comparingInt(i -> i);
        if(tieBreaking != TieBreaking.RANDOMISATION) {
            return byIndex;
        }

        final Comparator<Integer> byNumbers = Comparator.comparingDouble(tieNumbers::distanceOf);
        return byNumbers.thenComparing(byIndex);
    }

    /**
     * Stone's tie-breaking: the rows nearer than the k-th distance get the weight 1/k each, and
     *   the rows at the k-th distance share the remaining weight equally.
     *
     * @param neighbours min(k, n).
     */
    private double[] stone(final IntPredicate isInside, final IntPredicate isTied, final int neighbours) {
        final int[] inside = rowsWhere(isInside).toArray();
        final int[] tied = rowsWhere(isTied).toArray();
        final double tiedShare = (double) (neighbours - inside.length) / tied.length;

        final double[] prediction = new double[outputFeatures.size()];
        for(int j = 0; j < prediction.length; ++j) {
            final int output = j;
            final double insideSum = sumOf(Arrays.stream(inside), output);
            final double tiedSum = sumOf(Arrays.stream(tied), output);

            prediction[j] = (insideSum + tiedShare * tiedSum) / neighbours;
        }

        return prediction;
    }

    private IntStream rowsWhere(final IntPredicate condition) {
        return IntStream.range(0, inputs.length)
                        .filter(condition);
    }

    private double[] meanOf(final IntStream rows) {
        final int[] selected = rows.toArray();
        final double[] prediction = new double[outputFeatures.size()];
        for(int j = 0; j < prediction.length; ++j) {
            final int output = j;
            prediction[j] = Arrays.stream(selected)
                                  .mapToDouble(i -> outputs[i][output])
                                  .summaryStatistics()
                                  .getAverage();
        }

        return prediction;
    }

    private double sumOf(final IntStream rows, final int output) {
        final DoubleSummaryStatistics statistics = rows.mapToDouble(i -> outputs[i][output])
                                                       .summaryStatistics();

        return statistics.getSum();
    }

    private static double squaredDistance(final double[] a, final double[] b) {
        double sum = 0.0;
        for(int i = 0; i < a.length; ++i) {
            final double difference = a[i] - b[i];
            sum += difference * difference;
        }

        return sum;
    }

    /**
     * @return The input values in the order of the input features.
     * @throws IllegalArgumentException if a value is not a finite number.
     */
    private double[] finiteInputsOf(final TypedEObject input) {
        final double[] values = valuesOf(input, inputFeatures);
        for(int i = 0; i < values.length; ++i) {
            if(!Double.isFinite(values[i])) {
                final String name = inputFeatures.get(i).getName();
                throw new IllegalArgumentException("The input '" + name + "' of the kNN model is " + values[i]
                                                   + ", but kNN needs finite inputs.");
            }
        }

        return values;
    }

    private static double[] valuesOf(final TypedEObject object, final List<EStructuralFeature> features) {
        return features.stream()
                       .mapToDouble(object::eGetAsDouble)
                       .toArray();
    }

    private static String names(final List<EStructuralFeature> features) {
        return features.stream()
                       .map(EStructuralFeature::getName)
                       .toList()
                       .toString();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The training rows are never changed after the construction, and every call keeps its
     *   distances and its queue to itself.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }
}
