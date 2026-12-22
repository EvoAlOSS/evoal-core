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

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;

/**
 * k-nearest-neighbour regression. For an input, the function finds the k training rows nearest
 *   to it (Euclidean distance on the inputs) and predicts each output as the mean of their
 *   outputs, with the rows tied at the k-th distance counted by the {@link TieBreaking} rule.
 *   Two rows are tied when their squared distances differ by at most {@link #TIE_TOLERANCE}
 *   times the larger one. If a squared distance of a query exceeds the range of a double, all
 *   distances of the query are computed from the values scaled by the same power of two, which
 *   keeps their order and their ties, so every finite input is predicted.
 *   All outputs are predicted from the same neighbours. If k is at least the number of training
 *   rows, every prediction is the mean of all rows.
 * <p>
 * The training rows are two matrices of the same number of rows, the inputs and the outputs, whose
 *   columns are the features of the input and the output space in their order. The learner gives
 *   it the complete rows only, so a row with a missing value in any input or output is left out
 *   for all outputs.
 */
@Slf4j
public class KNNFunction extends ModelFunction {
    /**
     * The relative tolerance of a tie: the squared distances a and b of two rows are tied when
     *   |a - b| is at most this tolerance times the larger one. It absorbs the rounding of the
     *   distances, so that rows on a decimal grid at the same distance count as tied.
     */
    public static final double TIE_TOLERANCE = 1e-12;

    private final List<EStructuralFeature> inputFeatures;

    /**
     * The inputs of the training rows, one array per row in the order of {@link #inputFeatures}.
     */
    private final double[][] inputs;

    /**
     * The number of neighbours.
     */
    @Getter
    private final int k;

    private final List<EStructuralFeature> outputFeatures;

    /**
     * The outputs of the training rows, one array per row in the order of {@link #outputFeatures}.
     */
    private final double[][] outputs;

    /**
     * The rule for the rows tied at the k-th distance.
     */
    @Getter
    private final TieBreaking tieBreaking;

    /**
     * The numbers of the tie breaking by randomisation, {@code null} for the other rules.
     */
    private final TieNumbers tieNumbers;

    /**
     * Creates the function from training rows.
     *
     * @param input The input space of the model.
     * @param output The output space of the model.
     * @param inputs The inputs of the training rows, one array per row in the order of the input space. The
     *   function keeps a copy.
     * @param outputs The outputs of the training rows, one array per row in the order of the output space. The
     *   function keeps a copy.
     * @param k The number of neighbours, at least 1.
     * @param tieBreaking The rule for the rows tied at the k-th distance, not
     *   {@link TieBreaking#RANDOMISATION}, which needs its numbers.
     * @throws IllegalArgumentException as {@link #KNNFunction(Space, Space, double[][], double[][], int, TieBreaking,
     *   TieNumbers)}.
     */
    public KNNFunction(final @NonNull Space input,
                       final @NonNull Space output,
                       final @NonNull double[][] inputs,
                       final @NonNull double[][] outputs,
                       final int k,
                       final @NonNull TieBreaking tieBreaking) {
        this(input, output, inputs, outputs, k, tieBreaking, null);
    }

    /**
     * Creates the function from training rows.
     *
     * @param input The input space of the model.
     * @param output The output space of the model.
     * @param inputs The inputs of the training rows, one array per row in the order of the input space. The
     *   function keeps a copy.
     * @param outputs The outputs of the training rows, one array per row in the order of the output space. The
     *   function keeps a copy.
     * @param k The number of neighbours, at least 1.
     * @param tieBreaking The rule for the rows tied at the k-th distance.
     * @param tieNumbers The numbers of the tie breaking by randomisation, one per training row. Required for
     *   {@link TieBreaking#RANDOMISATION}, {@code null} for the other rules.
     * @throws IllegalArgumentException if k is below 1, if there is no training row, if the inputs and the outputs
     *   have different numbers of rows, if a row has another number of values than the space has features, if a
     *   value is not a finite number, or if the numbers are missing, not needed or do not match the number of
     *   training rows.
     */
    public KNNFunction(final @NonNull Space input,
                       final @NonNull Space output,
                       final @NonNull double[][] inputs,
                       final @NonNull double[][] outputs,
                       final int k,
                       final @NonNull TieBreaking tieBreaking,
                       final TieNumbers tieNumbers) {
        super("de.evoal.surrogate.knn.ml.knn", input, output);

        if(k < 1) {
            throw new IllegalArgumentException("The kNN model needs k >= 1, but k is " + k + ".");
        }

        this.inputFeatures = input.stream().toList();
        this.outputFeatures = output.stream().toList();
        this.k = k;
        this.tieBreaking = tieBreaking;
        requireSameNumberOfRows(inputs, outputs);
        this.inputs = checkedCopy(inputs, inputFeatures, "input");
        this.outputs = checkedCopy(outputs, outputFeatures, "output");
        this.tieNumbers = checkedTieNumbers(tieBreaking, tieNumbers, this.inputs.length);

        final String rule = tieBreaking.getDlType();
        log.info("kNN model with k = {} and the tie-breaking '{}' on {} training rows.", k, rule, this.inputs.length);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The step {@code 'model-prediction'} of surrogate.api checks before that every input is a finite number.
     */
    @Override
    public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
        final double[] query = valuesOf(input, inputFeatures);
        final double[] prediction = predict(query);
        for(int j = 0; j < outputFeatures.size(); ++j) {
            final EStructuralFeature feature = outputFeatures.get(j);
            output.eSet(feature, prediction[j]);
        }
    }

    /**
     * @param rows The inputs or the outputs of the training rows.
     * @param features The features of the columns.
     * @param role {@code input} or {@code output}, for the messages.
     * @return A copy of the rows.
     * @throws IllegalArgumentException if there is no row, a row has another number of values than there are
     *   features, or a value is not a finite number.
     */
    private static double[][] checkedCopy(final double[][] rows, final List<EStructuralFeature> features,
                                          final String role) {
        if(rows.length == 0) {
            throw new IllegalArgumentException("The kNN model needs at least one training row, but has none.");
        }

        final double[][] copy = new double[rows.length][];
        for(int i = 0; i < rows.length; ++i) {
            final double[] row = rows[i];
            if(row.length != features.size()) {
                final String names = names(features);
                throw new IllegalArgumentException("A training row of the kNN model has " + row.length + " " + role
                                                   + " values, but the model has the " + role + "s " + names + ".");
            }
            requireFinite(row, features, role);
            copy[i] = row.clone();
        }

        return copy;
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
                                               + "' of the kNN model needs one number per training row, but has "
                                               + "none.");
        }
        final int numbers = tieNumbers.rows().length;
        if(numbers != rows) {
            throw new IllegalArgumentException("The tie breaking '" + randomisation + "' of the kNN model has "
                                               + numbers + " numbers for " + rows + " training rows.");
        }

        return tieNumbers;
    }

    /**
     * @return A copy of the matrix.
     */
    private static double[][] copyOf(final double[][] matrix) {
        return Arrays.stream(matrix)
                     .map(double[]::clone)
                     .toArray(double[][]::new);
    }

    /**
     * @return The number of training rows.
     */
    public int getNumberOfRows() {
        return inputs.length;
    }

    /**
     * @return The numbers of the tie breaking by randomisation, empty for the other rules.
     */
    public Optional<TieNumbers> getTieNumbers() {
        return Optional.ofNullable(tieNumbers);
    }

    /**
     * @return A copy of the inputs of the training rows, one array per row in the order of the input space.
     */
    public double[][] getTrainingInputs() {
        return copyOf(inputs);
    }

    /**
     * @return A copy of the outputs of the training rows, one array per row in the order of the output space.
     */
    public double[][] getTrainingOutputs() {
        return copyOf(outputs);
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

    private static String names(final List<EStructuralFeature> features) {
        return features.stream()
                       .map(EStructuralFeature::getName)
                       .toList()
                       .toString();
    }

    /**
     * @param x The input values of the query.
     * @return The exponent s, at least 0, for which the values of the query and of the training rows scaled by
     *   {@code 2^-s} are below {@code 2^(501 - b)}, where {@code 2^b} is at least the number of inputs. Their
     *   differences are then below {@code 2^(502 - b)}, and a sum of their squares stays below {@code 2^1004}.
     */
    private int overflowFreeScale(final double[] x) {
        double largest = 0.0;
        for(final double value : x) {
            final double magnitude = Math.abs(value);
            largest = Math.max(largest, magnitude);
        }
        for(final double[] row : inputs) {
            for(final double value : row) {
                final double magnitude = Math.abs(value);
                largest = Math.max(largest, magnitude);
            }
        }

        final int bits = Integer.SIZE - Integer.numberOfLeadingZeros(x.length);
        final int exponent = Math.getExponent(largest);

        return Math.max(0, exponent - 500 + bits);
    }

    /**
     * @param x The input values in the order of the input features.
     * @return The prediction per output feature.
     */
    private double[] predict(final double[] x) {
        final double[] distances = squaredDistancesTo(x);
        final int neighbours = Math.min(k, distances.length);
        final double kthDistance = kthDistance(distances, neighbours);
        final IntPredicate isTied = i -> tied(distances[i], kthDistance);
        final IntPredicate isInside = i -> distances[i] < kthDistance && !isTied.test(i);

        return switch(tieBreaking) {
            case BY_INDICES, RANDOMISATION -> {
                final IntStream rows = selected(distances, isInside, isTied, neighbours);
                yield meanOf(rows);
            }
            case ALL_TIED -> {
                final IntPredicate isWithin = isInside.or(isTied);
                final IntStream rows = rowsWhere(isWithin);
                yield meanOf(rows);
            }
            case STONE -> stone(isInside, isTied, neighbours);
        };
    }

    /**
     * @throws IllegalArgumentException naming the feature and the value if a value of the row is not a finite number.
     */
    private static void requireFinite(final double[] row, final List<EStructuralFeature> features, final String role) {
        for(int j = 0; j < row.length; ++j) {
            if(!Double.isFinite(row[j])) {
                final String name = features.get(j).getName();
                throw new IllegalArgumentException("The " + role + " '" + name + "' of a training row of the kNN "
                                                   + "model is " + row[j] + ", but the model needs a finite "
                                                   + "number.");
            }
        }
    }

    /**
     * @throws IllegalArgumentException if the inputs and the outputs have different numbers of rows.
     */
    private static void requireSameNumberOfRows(final double[][] inputs, final double[][] outputs) {
        if(inputs.length != outputs.length) {
            throw new IllegalArgumentException("The kNN model has " + inputs.length + " training rows of inputs, "
                                               + "but " + outputs.length + " of outputs.");
        }
    }

    private IntStream rowsWhere(final IntPredicate condition) {
        return IntStream.range(0, inputs.length)
                        .filter(condition);
    }

    /**
     * @param scale The exponent of {@link #overflowFreeScale(double[])}.
     * @return The squared distance of the values scaled by {@code 2^-scale}.
     */
    private static double scaledSquaredDistance(final double[] a, final double[] b, final int scale) {
        double sum = 0.0;
        for(int i = 0; i < a.length; ++i) {
            final double scaledA = Math.scalb(a[i], -scale);
            final double scaledB = Math.scalb(b[i], -scale);
            final double difference = scaledA - scaledB;
            sum += difference * difference;
        }

        return sum;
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
        final Comparator<Integer> tiedOrder = tiedFirst();
        final IntStream tied = rowsWhere(isTied).boxed()
                                                .sorted(tiedOrder)
                                                .limit(neighbours - inside.length)
                                                .mapToInt(Integer::intValue);
        final Comparator<Integer> nearerFirst = Comparator.comparingDouble(i -> distances[i]);
        final Comparator<Integer> order = nearerFirst.thenComparingInt(i -> i);
        final IntStream insideRows = Arrays.stream(inside);

        return IntStream.concat(insideRows, tied)
                        .boxed()
                        .sorted(order)
                        .mapToInt(Integer::intValue);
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
     * The squared distances of the training rows to a query. If a squared distance overflows, which a difference of
     *   about 1.4e154 or more causes although all values are finite, all distances of the query are computed again
     *   from the values scaled by the power of two {@code 2^-scale} of {@link #overflowFreeScale(double[])}. Scaling
     *   by a power of two is exact, so the scaled distances are the distances times {@code 2^(-2 scale)}, and their
     *   order and their ties stay the same. Only a squared distance below about {@code 2^(2 scale - 1022)} loses
     *   precision or becomes 0. Without an overflow the distances are those of {@link #squaredDistance}.
     *
     * @param x The input values of the query in the order of the input features.
     * @return The squared distance of each training row, all finite, possibly scaled by the same power of two.
     */
    private double[] squaredDistancesTo(final double[] x) {
        final double[] distances = new double[inputs.length];
        boolean overflow = false;
        for(int i = 0; i < inputs.length; ++i) {
            distances[i] = squaredDistance(x, inputs[i]);
            overflow |= Double.isInfinite(distances[i]);
        }
        if(!overflow) {
            return distances;
        }

        final int scale = overflowFreeScale(x);
        for(int i = 0; i < inputs.length; ++i) {
            distances[i] = scaledSquaredDistance(x, inputs[i], scale);
        }

        return distances;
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
            final IntStream insideRows = Arrays.stream(inside);
            final IntStream tiedRows = Arrays.stream(tied);
            final double insideSum = sumOf(insideRows, output);
            final double tiedSum = sumOf(tiedRows, output);

            prediction[j] = (insideSum + tiedShare * tiedSum) / neighbours;
        }

        return prediction;
    }

    private double sumOf(final IntStream rows, final int output) {
        final DoubleSummaryStatistics statistics = rows.mapToDouble(i -> outputs[i][output])
                                                       .summaryStatistics();

        return statistics.getSum();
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

    private static double[] valuesOf(final TypedEObject object, final List<EStructuralFeature> features) {
        return features.stream()
                       .mapToDouble(object::eGetAsDouble)
                       .toArray();
    }
}
