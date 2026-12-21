package de.evoal.surrogate.simple.linear;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.apache.commons.math3.stat.regression.SimpleRegression;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.simple.regression.Observation;
import de.evoal.surrogate.simple.regression.SimpleRegressionLearner;

/**
 * Learns the model {@code 'linear-regression'} by ordinary least squares.
 */
@Dependent
@Named("de.evoal.surrogate.simple.ml.linear-regression-learner")
public class LinearFunctionLearner extends SimpleRegressionLearner {
    /**
     * Creates a learner without rows.
     */
    public LinearFunctionLearner() {
        super(LinearFunction.TYPE);
    }

    @Override
    protected ModelFunction createFunction(final double @NonNull [] coefficients) {
        final double intercept = coefficients[0];
        final double slope = coefficients[1];

        return new LinearFunction(inputFeatures, outputFeatures, slope, intercept);
    }

    @Override
    protected double[] estimate(final @NonNull List<Observation> observations) {
        final SimpleRegression regression = new SimpleRegression(true);
        for(final Observation observation : observations) {
            final double input = observation.input();
            final double output = observation.output();
            regression.addData(input, output);
        }

        final double intercept = regression.getIntercept();
        final double slope = regression.getSlope();

        return new double[] {intercept, slope};
    }

    @Override
    protected int numberOfCoefficients() {
        return 2;
    }
}
