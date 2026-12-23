package de.evoal.surrogate.adaption.interval.model;

import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.pson.Parameter;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.apache.commons.math3.distribution.NormalDistribution;
import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;
import smile.tensor.DenseMatrix;
import smile.tensor.ScalarType;
import de.evoal.core.api.math.EvoalMath;

@Slf4j
public final class PredictiveErrorData {
    private final static String NAMESPACE = "de.evoal.surrogate.adaption.interval";
    private final static String SIGMA = NAMESPACE + ".prediction-error-sigma";
    private final static String EPSILON = NAMESPACE + ".prediction-error-epsilon";
    private final static String TRAINING = NAMESPACE + ".prediction-error-training";
    private final static String CALCULATED = NAMESPACE + ".prediction-error-calculated";
    private final static String DELTA = NAMESPACE + ".prediction-error-delta";
    private final static String ISV = NAMESPACE + ".prediction-error-isv";
    private final static String ISM = NAMESPACE + ".prediction-error-ism";

    @Getter
    private final double [] predictionErrors;
    private final int numberOfPoints;
    private final double[] calculatedValues;
    @Setter
    private DenseMatrix independentSmoothingMatrix;
    @Setter
    private DenseMatrix independentSmoothingVector;
    @Setter
    private double[] delta;
    @Setter
    private double[] sigma;
    private double[][] trainingPoints;
    final NormalDistribution distribution = new NormalDistribution();

    public PredictiveErrorData(final int numberOfPoints) {
        this.numberOfPoints = numberOfPoints;
        predictionErrors = new double[numberOfPoints];
        calculatedValues = new double[numberOfPoints];
    }

    public PredictiveErrorData(final ModelReader reader) {
        final EStructuralFeature firstOutput = reader.getOutput().iterator().next();
        final Collection<Parameter> information = reader.getOutputFeatureInformation(firstOutput);
        final Map<String, Object> parameterMap = information == null ? Map.of() : toMap(information);
        if(!parameterMap.containsKey(EPSILON)) {
            throw new IllegalStateException("The surrogate model contains no prediction error data. Calculate it during"
                                            + " training with 'predictive-error'.");
        }


        parameterMap.keySet().forEach(s -> log.info(" attached parameter: {}", s));

        sigma = (double[]) parameterMap.get(SIGMA);
        predictionErrors = (double[]) parameterMap.get(EPSILON);
        trainingPoints = (double[][]) parameterMap.get(TRAINING);
        calculatedValues = (double[]) parameterMap.get(CALCULATED);
        delta = (double[])parameterMap.get(DELTA);
        independentSmoothingVector = (DenseMatrix)parameterMap.get(ISV);
        independentSmoothingMatrix = (DenseMatrix)parameterMap.get(ISM);

        numberOfPoints = predictionErrors.length;
    }

    public void setPredictionError(final int index, final double predictionError) {
        this.predictionErrors[index] = predictionError;
    }

    public void setCalculatedValue(final int index, final double calculatedValue) {
        this.calculatedValues[index] = calculatedValue;
    }

    public void attachTo(final ModelWriter writer, final EStructuralFeature feature) {
        attach(writer, feature, SIGMA, sigma);
        attach(writer, feature, EPSILON, predictionErrors);
        attach(writer, feature, TRAINING, trainingPoints);
        attach(writer, feature, CALCULATED, calculatedValues);
        attach(writer, feature, DELTA, delta);
        attach(writer, feature, ISV, independentSmoothingVector);
        attach(writer, feature, ISM, independentSmoothingMatrix);
    }

    private void attach(final ModelWriter writer, final EStructuralFeature feature, final String name, final Object value) {
        final Parameter parameter = Parameter.builder()
                .name(name)
                .value(value)
                .build();

        writer.addOutputFeatureInformation(feature, parameter);
    }

    public static Map<String, Object> toMap(final Collection<Parameter> parameters) {
        return parameters.stream().collect(Collectors.toMap(Parameter::getName, Parameter::getValue));
    }

    /**
     * The boundaries of the prediction interval at a candidate. The kernel compares the prepared
     *   inputs (the inputs that the model sees); the prediction, the errors and the boundaries
     *   are in the original unit of the output.
     *
     * @param candidate The candidate, in the original unit.
     * @param regressionIndex The index of the output feature.
     * @param function The SVR of the model.
     * @param pipeline The prediction pipeline of the model.
     * @param confidence The confidence of the interval.
     * @param helper Unused.
     * @return The lower and the upper boundary.
     */
    public Pair<Double, Double> calculateBoundaries(final TypedEObject candidate, final int regressionIndex, final KernelBasedSVRFunction function,
                                                    final PredictionPipeline pipeline, final double confidence, final EAnnotationHelper helper) {
        final Space outputSpace = function.getOutput();

        final EStructuralFeature oFeature = new ArrayList<>(outputSpace).get(regressionIndex);

        final TypedEObject prepared = pipeline.prepare(candidate);
        final TypedEObject output = outputSpace.newEObject();

        pipeline.predict(candidate, output);

        // Calculating Ω
        final DenseMatrix omega = DenseMatrix.zeros(ScalarType.Float64, 1, numberOfPoints);
        final double[] kernelValues = kernelValues(function, prepared);
        IntStream.range(0, trainingPoints.length)
                .forEach(i -> omega.set(0, i, kernelValues[i]));

        final DenseMatrix candidateSmoothing = omega
                .mm(independentSmoothingMatrix)
                .add(independentSmoothingVector);

        // calculate bias
        double bias = 0.0;
        for(int i = 0; i < numberOfPoints; ++i) {
            bias += candidateSmoothing.get(0, i) * calculatedValues[i];
        }

        bias -= output.eGetAsDouble(oFeature);

        // calculate variance
        double variance = 0.0;
        for(int i = 0; i < sigma.length; ++i) {
            //variance += candidateSmoothing.get(0, i) * sigma[i];
            variance += candidateSmoothing.get(0, i) * sigma[i] * sigma[i] * candidateSmoothing.get(0, i);
        }

        // calculate standard
        double std = 0.0;
        double stdDelta = 1.0;
        for(int i = 0; i < predictionErrors.length; ++i) {
            std += candidateSmoothing.get(0, i) * EvoalMath.square(predictionErrors[i]);
            stdDelta += candidateSmoothing.get(0, i) * delta[i];
        }

        final double adjustedStd = std / stdDelta;
        final double quantile = distribution.inverseCumulativeProbability(confidence);
        final double v = quantile * Math.sqrt(adjustedStd + variance);
        final double lower = output.eGetAsDouble(oFeature) - bias - v;
        final double upper = output.eGetAsDouble(oFeature) - bias + v;

        return new Pair<>(lower, upper);
    }

    /**
     * The kernel values of the SVR between a prepared candidate and the prepared training inputs, the values that the
     *   SVR itself computes for the candidate.
     *
     * @param function The SVR of the model.
     * @param prepared The candidate after the preparation steps of the model.
     * @return One kernel value per training input, in the order of the training inputs.
     */
    double[] kernelValues(final KernelBasedSVRFunction function, final TypedEObject prepared) {
        final Space inputSpace = function.getInput();
        final double[] candidate = new double[inputSpace.size()];

        int j = 0;
        for(final EStructuralFeature feature : inputSpace) {
            candidate[j] = prepared.eGetAsDouble(feature);
            j++;
        }

        final double[] result = new double[trainingPoints.length];
        for(int i = 0; i < trainingPoints.length; ++i) {
            result[i] = function.getRegression()
                                .kernel()
                                .k(candidate, trainingPoints[i]);
        }

        return result;
    }

    public void setTrainingData(final double[][] trainingPoints) {
        this.trainingPoints = trainingPoints;
    }
}
