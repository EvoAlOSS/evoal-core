package de.evoal.pipeline.impl.components.split;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.evaluation.EvaluationExecutor;

import de.evoal.pipeline.api.split.RowDistance;
import de.evoal.pipeline.api.split.SplitPart;
import de.evoal.pipeline.api.split.SplitRounding;
import de.evoal.pipeline.api.split.SplitScheme;

/**
 * The split of Kennard and Stone (DL type {@code 'kennard-stone-split'}): the rows in the order of {@link KennardStone}
 *   over the {@code features}, the first ones to the first part, the next to the second, and the rest to the last
 *   part, as many as {@link SplitRounding#totals} gives each part, remainders of the same size to the earlier part.
 *   The order is computed only for the rows of the parts before the last. It uses no random numbers. It starts a pool
 *   of its own with as many threads as {@code core:evaluation-threads} gives ({@link EvaluationExecutor#threadCount}).
 */
@Slf4j
@Dependent
@Named(KennardStoneSplit.NAME)
public class KennardStoneSplit implements SplitScheme {
    /**
     * The CDI name of the scheme.
     */
    static final String NAME = "de.evoal.pipeline.split.kennard-stone-split";

    /**
     * The name of the DL type, for messages.
     */
    private static final String TYPE = "kennard-stone-split";

    @Inject
    private Blackboard board;

    /**
     * The distance between two rows.
     */
    private RowDistance distance;

    /**
     * The names of the data of the features.
     */
    private List<String> features;

    /**
     * The number of threads, at least 1.
     */
    private int threads;

    /**
     * Creates a scheme that is configured by {@link #init(EObject)}.
     */
    public KennardStoneSplit() {
    }

    /**
     * Creates a configured scheme, e.g. for tests.
     *
     * @param features The names of the data of the features.
     * @param distance The distance between two rows, not fitted yet.
     * @param threads The number of threads, at least 1.
     */
    public KennardStoneSplit(final @NonNull List<String> features, final @NonNull RowDistance distance,
                             final int threads) {
        this.features = List.copyOf(features);
        this.distance = distance;
        this.threads = threads;
    }

    @Override
    public int[] assign(final @NonNull List<TypedEObject> rows, final @NonNull List<SplitPart> parts) {
        final double[][] values = valuesOf(rows);
        final double[] shares = parts.stream()
                                     .mapToDouble(SplitPart::share)
                                     .toArray();
        final int[] earlierFirst = IntStream.range(0, parts.size())
                                            .toArray();
        final int numberOfRows = rows.size();
        final int[] totals = SplitRounding.totals(numberOfRows, shares, earlierFirst);
        final int last = parts.size() - 1;
        final int chosen = numberOfRows - totals[last];
        final boolean needsDistance = chosen > 0 && numberOfRows > 1;
        if(needsDistance) {
            requireNotAllConstant(values);
            distance.fit(values, features);
        }

        final KennardStone kennardStone = new KennardStone(distance, threads);
        final KennardStone.Selection selection = kennardStone.select(values, chosen);
        final int[] assignment = new int[numberOfRows];
        Arrays.fill(assignment, last);
        final int[] order = selection.order();
        int position = 0;
        for(int part = 0; part < last; ++part) {
            for(int count = 0; count < totals[part]; ++count) {
                assignment[order[position]] = part;
                ++position;
            }
        }

        warnAboutReplicates(selection, parts);

        return assignment;
    }

    /**
     * @return The data of the name in the rows.
     * @throws IllegalArgumentException if the rows have no such data.
     */
    private static EStructuralFeature featureOf(final TypedEObject row, final String data) {
        final EStructuralFeature feature = row.eClass()
                                              .getEStructuralFeature(data);
        if(feature == null) {
            throw new IllegalArgumentException("The rows have no data '" + data + "'.");
        }

        return feature;
    }

    @Override
    public KennardStoneSplit init(final EObject configuration) throws InitializationException {
        features = SplitData.namesOf(configuration, "features");
        final EStructuralFeature distanceAttribute = configuration.eClass()
                                                                  .getEStructuralFeature("distance");
        final EObject distanceConfiguration = (EObject) configuration.eGet(distanceAttribute);
        distance = BeanFactory.createComponent(RowDistance.class, distanceConfiguration);
        threads = EvaluationExecutor.threadCount(board);

        return this;
    }

    /**
     * @return Whether the rows have equal values of every feature, also 0 and -0.
     */
    private static boolean isSamePoint(final double[] first, final double[] second) {
        return IntStream.range(0, first.length)
                        .allMatch(feature -> first[feature] == second[feature]);
    }

    /**
     * @throws IllegalArgumentException if every feature has the same value in all rows: every distance would be 0.
     */
    private void requireNotAllConstant(final double[][] values) {
        final double[] first = values[0];
        final boolean isConstant = Arrays.stream(values)
                                         .allMatch(row -> isSamePoint(row, first));
        if(!isConstant) {
            return;
        }

        final String names = SplitData.listOf(features);
        final String verb = features.size() == 1 ? "has" : "have";
        throw new IllegalArgumentException("The data " + names + " of 'features' of '" + TYPE + "' " + verb + " the "
                                           + "same values in all " + values.length + " rows, so every distance is 0 "
                                           + "and no row is farther from the others than any other.");
    }

    /**
     * @return The value of the data in the row.
     * @throws IllegalArgumentException if the row has no value of it or the value is not a finite number.
     */
    private static double valueOf(final TypedEObject row, final int index, final EStructuralFeature data) {
        final int number = index + 1;
        if(!row.eIsSet(data)) {
            throw new IllegalArgumentException("The row " + number + " has no value of the data '" + data.getName()
                                               + "', which 'features' of '" + TYPE + "' names. Every row needs one.");
        }

        final Object value = row.eGet(data);
        final double result = value instanceof Number numeric ? numeric.doubleValue() : Double.NaN;
        if(!Double.isFinite(result)) {
            throw new IllegalArgumentException("The value '" + value + "' of the data '" + data.getName() + "' in "
                                               + "the row " + number + " is no finite number, but '" + TYPE + "' "
                                               + "needs one for every data of 'features'.");
        }

        return result;
    }

    /**
     * @return The values of the features of every row (first index the row).
     */
    private double[][] valuesOf(final List<TypedEObject> rows) {
        final double[][] result = new double[rows.size()][features.size()];
        if(rows.isEmpty()) {
            return result;
        }

        final TypedEObject firstRow = rows.getFirst();
        final List<EStructuralFeature> data = features.stream()
                                                      .map(name -> featureOf(firstRow, name))
                                                      .toList();
        for(int index = 0; index < rows.size(); ++index) {
            final TypedEObject row = rows.get(index);
            for(int feature = 0; feature < data.size(); ++feature) {
                final EStructuralFeature dataOfFeature = data.get(feature);
                result[index][feature] = valueOf(row, index, dataOfFeature);
            }
        }

        return result;
    }

    /**
     * Warns about rows of the last part at the distance 0 from a row of an earlier part.
     */
    private static void warnAboutReplicates(final KennardStone.Selection selection, final List<SplitPart> parts) {
        final int replicates = selection.replicates();
        if(replicates == 0) {
            return;
        }

        final String rowsText = replicates == 1 ? "1 row" : replicates + " rows";
        final String verb = replicates == 1 ? "is" : "are";
        final String lastPart = parts.getLast()
                                     .description();
        log.warn("'{}': {} of {} {} at the distance 0 from a row of an earlier part, i.e. at the same point of the "
                 + "features.", TYPE, rowsText, lastPart, verb);
    }
}
