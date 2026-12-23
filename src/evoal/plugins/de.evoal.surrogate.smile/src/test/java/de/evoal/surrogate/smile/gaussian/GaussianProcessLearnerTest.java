package de.evoal.surrogate.smile.gaussian;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.slf4j.LoggerFactory;

import smile.math.kernel.GaussianKernel;
import smile.regression.GaussianProcessRegression;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.smile.KernelConfigurations;

/**
 * {@link GaussianProcessLearner} learns on the training rows as the preparation steps leave them: Smile does not
 *   normalise the output, a 'z-score-normalisation' of the output does. A kernel matrix that is not positive definite
 *   stops with the kernel and the noise named, and a failing fit of the hyperparameters falls back to the configured
 *   kernel and noise with a warning, or without one if the configured kernel and noise fail as well.
 */
public class GaussianProcessLearnerTest {
    private static final Map<String, Object> GAUSSIAN = KernelConfigurations.kernel("gaussian", "σ", 0.2);

    private final EAttribute x = attribute("x:0");
    private final EAttribute y = attribute("y:0");
    private final Space data = space(x, y);
    private final Space inputs = data.subSpace(List.of(x));
    private final Space outputs = data.subSpace(List.of(y));

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private TypedEObject row(final double input, final double output) {
        final TypedEObject row = data.newEObject();
        row.eSet(x, input);
        row.eSet(y, output);

        return row;
    }

    private TypedEObject at(final double input) {
        final TypedEObject candidate = data.newEObject();
        candidate.eSet(x, input);

        return candidate;
    }

    private GaussianProcessFunction learn(final GaussianProcessLearner learner, final List<TypedEObject> rows) {
        learner.setFeatureSpaces(inputs, outputs);
        rows.forEach(learner::add);
        learner.learn();

        return (GaussianProcessFunction) learner.toFunction();
    }

    private double predict(final GaussianProcessFunction function, final double input) {
        final TypedEObject candidate = at(input);
        final TypedEObject predicted = data.newEObject();
        function.apply(candidate, predicted);

        return predicted.eGetAsDouble(y);
    }

    /**
     * The training rows of the Forrester process with the output as the given values.
     */
    private List<TypedEObject> forresterRows(final double[] values) {
        return IntStream.range(0, ForresterGaussianProcess.TRAINING.length)
                        .mapToObj(i -> row(ForresterGaussianProcess.TRAINING[i], values[i]))
                        .toList();
    }

    /**
     * @return The Forrester function at the training points.
     */
    private static double[] forrester() {
        final double[] values = new double[ForresterGaussianProcess.TRAINING.length];
        for(int i = 0; i < values.length; ++i) {
            values[i] = ForresterGaussianProcess.forrester(ForresterGaussianProcess.TRAINING[i]);
        }

        return values;
    }

    /**
     * Runs the action and collects the warnings that {@link GaussianProcessLearner} logs meanwhile.
     */
    private static <T> Logged<T> logged(final Supplier<T> action) {
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        final Logger logger = (Logger) LoggerFactory.getLogger(GaussianProcessLearner.class);
        final Level levelBefore = logger.getLevel();
        logger.setLevel(Level.WARN);
        appender.start();
        logger.addAppender(appender);

        try {
            final T result = action.get();
            final List<String> warnings = appender.list.stream()
                                                       .map(ILoggingEvent::getFormattedMessage)
                                                       .toList();

            return new Logged<>(result, warnings);
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }
    }

    /**
     * The result of an action and the warnings that it logged.
     */
    private record Logged<T>(T result, List<String> warnings) {
    }

    @Nested
    @DisplayName("given a constant output after a 'z-score-normalisation'")
    class ConstantOutput {
        /**
         * The output 7 at every row. The 'z-score-normalisation' fits μ = 7 and σ = 0, which counts as 1, so the
         *   learner gets the output 0 and the step after the prediction adds 7 again.
         */
        private static final double CONSTANT = 7.0;

        private static final double MEAN = CONSTANT;

        private static final double DEVIATION = 1.0;

        private final List<TypedEObject> rows = List.of(row(0.0, (CONSTANT - MEAN) / DEVIATION),
                                                        row(0.5, (CONSTANT - MEAN) / DEVIATION),
                                                        row(1.0, (CONSTANT - MEAN) / DEVIATION));

        @ParameterizedTest
        @ValueSource(ints = {0, 100})
        public void theModelPredictsTheConstant(final int iterations) {
            // given
            final GaussianProcessLearner learner = new GaussianProcessLearner(0.01, 1e-5, iterations, GAUSSIAN);
            final GaussianProcessFunction function = learn(learner, rows);

            // when
            final double atARow = predict(function, 0.5);
            final double between = predict(function, 0.25);
            final double beside = predict(function, 3.0);

            // then
            Assertions.assertEquals(CONSTANT, atARow * DEVIATION + MEAN, 1e-12);
            Assertions.assertEquals(CONSTANT, between * DEVIATION + MEAN, 1e-12);
            Assertions.assertEquals(CONSTANT, beside * DEVIATION + MEAN, 1e-12);
        }
    }

    @Nested
    @DisplayName("given Smile's 'normalize' and a 'z-score-normalisation' of the output")
    class NormalizeAndZScore {
        private final double[] values = forrester();

        private final int n = values.length;

        private final double mean = mean(values);

        /**
         * The standard deviation of the output divided by n, as 'z-score-normalisation' fits it.
         */
        private final double population = deviation(values, n);

        /**
         * The standard deviation of the output divided by n − 1, as Smile's 'normalize' computes it.
         */
        private final double sample = deviation(values, n - 1);

        private static double mean(final double[] values) {
            double sum = 0.0;
            for(final double value : values) {
                sum += value;
            }

            return sum / values.length;
        }

        private static double deviation(final double[] values, final int divisor) {
            final double mean = mean(values);
            double sum = 0.0;
            for(final double value : values) {
                sum += (value - mean) * (value - mean);
            }

            return Math.sqrt(sum / divisor);
        }

        private double[] zScored() {
            final double[] result = new double[n];
            for(int i = 0; i < n; ++i) {
                result[i] = (values[i] - mean) / population;
            }

            return result;
        }

        private GaussianProcessRegression<double[]> normalizedBySmile() {
            final double[][] points = new double[n][];
            for(int i = 0; i < n; ++i) {
                points[i] = new double[] {ForresterGaussianProcess.TRAINING[i]};
            }
            final GaussianProcessRegression.Options options =
                    new GaussianProcessRegression.Options(0.01, true, 1e-5, 0);

            return GaussianProcessRegression.fit(points, values, new GaussianKernel(0.2), options);
        }

        /**
         * The steps after the prediction undo the 'z-score-normalisation': y = y' σ + μ, so the slope that
         *   {@code PredictionPipeline.slope} gives for the step, and with which {@code 'prediction-interval'} maps a
         *   standard deviation back, is σ.
         */
        @Test
        public void theMeansAreEqualAndTheDeviationIsSmallerBySqrtOfNMinusOneOverN() {
            // given
            final GaussianProcessRegression<double[]> smile = normalizedBySmile();
            final List<TypedEObject> rows = forresterRows(zScored());
            final GaussianProcessLearner learner = new GaussianProcessLearner(0.01, 1e-5, 0, GAUSSIAN);
            final GaussianProcessFunction function = learn(learner, rows);
            final double ratio = Math.sqrt((n - 1.0) / n);

            for(final double point : new double[] {0.0, 0.35, 0.75, 1.0}) {
                final double[] estimation = new double[2];
                smile.predict(new double[] {point}, estimation);

                // when
                final double predicted = predict(function, point) * population + mean;
                final TypedEObject candidate = at(point);
                final double deviation = function.standardDeviation(candidate, y) * population;

                // then
                Assertions.assertEquals(estimation[0], predicted, 1e-12, "mean at " + point);
                Assertions.assertEquals(estimation[1] * ratio, deviation, 1e-9, "deviation at " + point);
            }

            Assertions.assertEquals(sample * ratio, population, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a kernel whose kernel matrix is not positive definite")
    class NotPositiveDefinite {
        /**
         * 21 rows of a sine on [−1, 1].
         */
        private final List<TypedEObject> rows = IntStream.rangeClosed(0, 20)
                                                         .mapToDouble(i -> -1.0 + i / 10.0)
                                                         .mapToObj(value -> row(value, Math.sin(3.0 * value)))
                                                         .toList();

        private final Map<String, Object> tanh = KernelConfigurations.kernel("hyperbolic-tangent", "scale", 1.0,
                                                                              "offset", 1.0);

        @ParameterizedTest
        @ValueSource(ints = {0, 100})
        public void theErrorNamesTheKernelAndTheNoise(final int iterations) {
            // given
            final GaussianProcessLearner learner = new GaussianProcessLearner(1e-6, 1e-5, iterations, tanh);

            // when
            final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                                                                         () -> learn(learner, rows));

            // then
            final String message = thrown.getMessage();
            Assertions.assertTrue(message.startsWith("The kernel matrix of the Gaussian process with the kernel "
                                                     + "'hyperbolic-tangent' plus the noise 1.0E-6 is not positive "
                                                     + "definite (LAPACK POTRF error code: "), message);
            Assertions.assertTrue(message.endsWith("). Raise 'noise' or choose a positive definite kernel."),
                                  message);
        }
    }

    @Nested
    @DisplayName("given a failing fit whose configured kernel fails as well")
    class FailingFitAndFallback {
        /**
         * 21 rows of a sine on [−1, 1]. The kernel matrix of the hyperbolic tangent kernel with a negative offset has
         *   a negative diagonal, tanh(x² − 1) < 0 for |x| < 1, so the fit and the configured kernel fail.
         */
        private final List<TypedEObject> rows = IntStream.rangeClosed(0, 20)
                                                         .mapToDouble(i -> -1.0 + i / 10.0)
                                                         .mapToObj(value -> row(value, Math.sin(3.0 * value)))
                                                         .toList();

        private final Map<String, Object> tanh = KernelConfigurations.kernel("hyperbolic-tangent", "scale", 1.0,
                                                                              "offset", -1.0);

        private final Logged<IllegalStateException> failed = logged(() -> {
            final GaussianProcessLearner learner = new GaussianProcessLearner(1e-6, 1e-5, 100, tanh);

            return Assertions.assertThrows(IllegalStateException.class, () -> learn(learner, rows));
        });

        @Test
        public void onlyTheErrorOfTheConfiguredKernelReachesTheUser() {
            // when
            final String message = failed.result()
                                         .getMessage();

            // then
            Assertions.assertTrue(message.startsWith("The kernel matrix of the Gaussian process with the kernel "
                                                     + "'hyperbolic-tangent' plus the noise 1.0E-6 is not positive "
                                                     + "definite ("), message);
        }

        @Test
        public void theLearnerDoesNotWarnAboutTheFit() {
            // when
            final List<String> warnings = failed.warnings();

            // then
            Assertions.assertEquals(List.of(), warnings);
        }
    }

    @Nested
    @DisplayName("given a fit of the hyperparameters that fails")
    class FailingFit {
        /**
         * From σ = 0.2 and the noise 1e-4, the line search of Smile's fit on the z-scored Forrester data reaches a
         *   negative σ, which Smile's Gaussian kernel rejects.
         */
        private final Logged<GaussianProcessFunction> learned = logged(() -> {
            final GaussianProcessLearner learner = new GaussianProcessLearner(1e-4, 1e-5, 100, GAUSSIAN);
            final double[] values = forrester();
            ForresterGaussianProcess.zScore(values);
            final List<TypedEObject> rows = forresterRows(values);

            return learn(learner, rows);
        });

        @Test
        public void theLearnerWarnsThatTheModelKeepsTheConfiguredKernelAndNoise() {
            // when
            final List<String> warnings = learned.warnings();

            // then
            Assertions.assertEquals(1, warnings.size(), warnings.toString());
            final String warning = warnings.get(0);
            Assertions.assertTrue(warning.startsWith("Fitting the hyperparameters of the kernel 'gaussian' and the "
                                                     + "noise of the Gaussian process failed ("), warning);
            Assertions.assertTrue(warning.endsWith("). The model keeps the configured kernel and the noise 1.0E-4."),
                                  warning);
        }

        @Test
        public void theModelHasTheConfiguredKernelAndNoise() {
            // when
            final GaussianProcessRegression<double[]> regression = learned.result()
                                                                         .getRegression();

            // then
            Assertions.assertArrayEquals(new double[] {0.2}, regression.kernel.hyperparameters());
            Assertions.assertEquals(1e-4, regression.noise);
        }
    }
}
