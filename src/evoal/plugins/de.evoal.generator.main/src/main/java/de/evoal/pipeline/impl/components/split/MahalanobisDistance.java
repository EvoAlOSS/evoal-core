package de.evoal.pipeline.impl.components.split;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.apache.commons.math3.linear.Array2DRowRealMatrix;
import org.apache.commons.math3.linear.RealMatrix;
import org.apache.commons.math3.linear.SingularValueDecomposition;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.split.RowDistance;

/**
 * The distance of Mahalanobis (DL type {@code 'mahalanobis-distance'}): d² = Δᵀ S⁻¹ Δ, with the vector Δ of the
 *   differences of the values and the covariance matrix S of the features over all rows, divisor n − 1.
 * <p>
 * S⁻¹ is computed as D⁻¹ R⁻¹ D⁻¹ from the correlation matrix R and the diagonal matrix D of the standard deviations,
 *   so that whether S has an inverse does not depend on the units of the features: R has none if its rank, as the
 *   singular value decomposition gives it, is less than the number of features.
 */
@Dependent
@Named(MahalanobisDistance.NAME)
public class MahalanobisDistance implements RowDistance {
    /**
     * The CDI name of the distance.
     */
    static final String NAME = "de.evoal.pipeline.split.mahalanobis-distance";

    /**
     * The name of the DL type, for messages.
     */
    private static final String TYPE = "mahalanobis-distance";

    /**
     * The inverse S⁻¹ of the covariance matrix.
     */
    private double[][] inverse = new double[0][0];

    /**
     * @param features The names of the features, for messages.
     * @return The correlation matrix of the features, with the divisor n − 1 of the covariances.
     * @throws IllegalArgumentException if a covariance is not finite.
     */
    private static double[][] correlationsOf(final double[][] rows, final double[] means, final double[] deviations,
                                             final List<String> features) {
        final int count = means.length;
        final double[][] result = new double[count][count];
        for(int row = 0; row < count; ++row) {
            result[row][row] = 1;
            for(int column = row + 1; column < count; ++column) {
                final double covariance = covarianceOf(rows, means, row, column);
                requireFiniteCovariance(covariance, features, row, column);
                final double correlation = covariance / (deviations[row] * deviations[column]);
                result[row][column] = correlation;
                result[column][row] = correlation;
            }
        }

        return result;
    }

    /**
     * @return The covariance of two features, divisor n − 1.
     */
    private static double covarianceOf(final double[][] rows, final double[] means, final int first,
                                       final int second) {
        final double sum = IntStream.range(0, rows.length)
                                    .mapToDouble(row -> (rows[row][first] - means[first])
                                                        * (rows[row][second] - means[second]))
                                    .sum();

        return sum / (rows.length - 1);
    }

    @Override
    public double distance(final double @NonNull [] first, final double @NonNull [] second) {
        final int features = inverse.length;
        final double[] differences = new double[features];
        for(int feature = 0; feature < features; ++feature) {
            differences[feature] = first[feature] - second[feature];
        }

        double sum = 0;
        for(int row = 0; row < features; ++row) {
            double rowSum = 0;
            for(int column = 0; column < features; ++column) {
                rowSum += inverse[row][column] * differences[column];
            }

            sum += differences[row] * rowSum;
        }

        // rounding can make the square of a distance close to 0 slightly negative
        final double square = Math.max(0, sum);

        return Math.sqrt(square);
    }

    @Override
    public void fit(final double @NonNull [][] rows, final @NonNull List<String> features) {
        requireEnoughRows(rows.length, features);

        final int count = features.size();
        final double[] means = new double[count];
        final double[] deviations = new double[count];
        for(int feature = 0; feature < count; ++feature) {
            final String name = features.get(feature);
            final double[] values = ScaledEuclideanDistance.columnOf(rows, feature);
            means[feature] = Arrays.stream(values)
                                   .average()
                                   .orElseThrow();
            deviations[feature] = StandardisedEuclideanDistance.standardDeviationOf(values);
            requireFinite("mean", means[feature], name, "the values of the data are too large");
            requireFinite("standard deviation", deviations[feature], name,
                          "the values of the data are too large or too far apart");
        }

        requireNoConstantFeature(features, deviations);

        final double[][] correlations = correlationsOf(rows, means, deviations, features);
        final RealMatrix matrix = new Array2DRowRealMatrix(correlations, false);
        final SingularValueDecomposition decomposition = new SingularValueDecomposition(matrix);
        if(decomposition.getRank() < count) {
            final String names = SplitData.listOf(features);
            throw new IllegalArgumentException("The covariance matrix of the data " + names + " of '" + TYPE
                                               + "' has no inverse: the data are collinear, one is a linear "
                                               + "combination of others.");
        }

        final RealMatrix inverseCorrelations = decomposition.getSolver()
                                                            .getInverse();
        inverse = new double[count][count];
        for(int row = 0; row < count; ++row) {
            for(int column = 0; column < count; ++column) {
                final double upper = inverseCorrelations.getEntry(row, column);
                final double lower = inverseCorrelations.getEntry(column, row);
                final double symmetric = (upper + lower) / 2;
                inverse[row][column] = symmetric / (deviations[row] * deviations[column]);
            }
        }
    }

    @Override
    public RowDistance init(final EObject configuration) throws InitializationException {
        return this;
    }

    /**
     * @param rows The number of rows.
     * @param features The names of the features.
     * @throws IllegalArgumentException if there are not more rows than features, which leaves the covariance matrix
     *   without an inverse.
     */
    private static void requireEnoughRows(final int rows, final List<String> features) {
        final int count = features.size();
        if(rows > count) {
            return;
        }

        final String names = SplitData.listOf(features);
        final String rowsText = rows == 1 ? "1 row" : rows + " rows";
        final String featuresText = count == 1 ? "1 feature" : count + " features";
        final int needed = count + 1;
        throw new IllegalArgumentException("The covariance matrix of the data " + names + " of '" + TYPE + "' has no "
                                           + "inverse: there are too few rows, " + rowsText + " for " + featuresText
                                           + ", but it needs at least " + needed + ".");
    }

    /**
     * @param quantity The name of the value, e.g. {@code mean}.
     * @param value The value.
     * @param feature The name of the feature of the value.
     * @param reason Why the value can be not finite.
     * @throws IllegalArgumentException if the value is not finite.
     */
    private static void requireFinite(final String quantity, final double value, final String feature,
                                      final String reason) {
        if(Double.isFinite(value)) {
            return;
        }

        throw new IllegalArgumentException("The " + quantity + " of the data '" + feature + "' of '" + TYPE + "' is "
                                           + value + ", but it has to be finite: " + reason + ".");
    }

    /**
     * @param features The names of the features.
     * @param first The position of the first feature of the covariance.
     * @param second The position of the second feature of the covariance.
     * @throws IllegalArgumentException if the covariance is not finite.
     */
    private static void requireFiniteCovariance(final double covariance, final List<String> features, final int first,
                                                final int second) {
        if(Double.isFinite(covariance)) {
            return;
        }

        final String firstName = features.get(first);
        final String secondName = features.get(second);
        throw new IllegalArgumentException("The covariance of the data '" + firstName + "' and '" + secondName
                                           + "' of '" + TYPE + "' is " + covariance + ", but it has to be finite: the "
                                           + "values of the data are too large or too far apart.");
    }

    /**
     * @throws IllegalArgumentException if a feature is constant, which leaves the covariance matrix without an
     *   inverse.
     */
    private static void requireNoConstantFeature(final List<String> features, final double[] deviations) {
        final List<String> constant = IntStream.range(0, features.size())
                                               .filter(feature -> deviations[feature] == 0)
                                               .mapToObj(features::get)
                                               .toList();
        if(constant.isEmpty()) {
            return;
        }

        final String names = SplitData.listOf(features);
        final String constantNames = SplitData.listOf(constant);
        final String verb = constant.size() == 1 ? "is" : "are";
        throw new IllegalArgumentException("The covariance matrix of the data " + names + " of '" + TYPE + "' has no "
                                           + "inverse: " + constantNames + " " + verb + " constant.");
    }
}
