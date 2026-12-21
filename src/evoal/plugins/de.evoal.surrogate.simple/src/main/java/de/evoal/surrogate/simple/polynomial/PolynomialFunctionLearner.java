package de.evoal.surrogate.simple.polynomial;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.apache.commons.math3.linear.SingularMatrixException;
import org.apache.commons.math3.stat.regression.OLSMultipleLinearRegression;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.training.ModelLearner;
import de.evoal.surrogate.simple.regression.Observation;
import de.evoal.surrogate.simple.regression.SimpleRegressionLearner;

/**
 * Learns the model {@code 'polynomial-regression'} by ordinary least squares on the powers x, …, x^d of the input,
 *   with the QR decomposition of Commons Math. The input is used as it is, without a standardisation of its own. An
 *   input that is far from 0 compared with its range needs {@code 'z-score-normalisation'} in the configuration.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.polynomial-regression-learner")
public class PolynomialFunctionLearner extends SimpleRegressionLearner {
    private int degree;

    @Inject
    private AttributeHelper helper;

    /**
     * Creates a learner that is configured by {@link #init(EObject)}.
     */
    public PolynomialFunctionLearner() {
        super(PolynomialFunction.TYPE);
    }

    /**
     * Creates a configured learner, e.g., for tests.
     *
     * @param degree The degree of the polynomial, at least 1.
     */
    PolynomialFunctionLearner(final int degree) {
        this();

        this.degree = degree;
    }

    @Override
    protected ModelFunction createFunction(final double @NonNull [] coefficients) {
        return new PolynomialFunction(inputFeatures, outputFeatures, coefficients);
    }

    @Override
    protected double[] estimate(final @NonNull List<Observation> observations) {
        final double[] outputs = observations.stream()
                                             .mapToDouble(Observation::output)
                                             .toArray();
        final double[][] powers = observations.stream()
                                              .map(observation -> powersOf(observation.input()))
                                              .toArray(double[][]::new);

        // adds the column of ones for the intercept itself
        final OLSMultipleLinearRegression regression = new OLSMultipleLinearRegression();
        regression.newSampleData(outputs, powers);

        try {
            return regression.estimateRegressionParameters();
        } catch(final SingularMatrixException e) {
            throw withoutSolution("its powers up to " + degree + " are linearly dependent", e);
        }
    }

    @Override
    public ModelLearner init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        degree = helper.lookup(configuration, "degree");

        return this;
    }

    @Override
    protected int numberOfCoefficients() {
        return degree + 1;
    }

    /**
     * @return x, x², …, x^d.
     */
    private double[] powersOf(final double input) {
        final double[] powers = new double[degree];
        double power = 1.0;
        for(int i = 0; i < degree; ++i) {
            power *= input;
            powers[i] = power;
        }

        return powers;
    }
}
