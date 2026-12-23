package de.evoal.surrogate.smile.gaussian;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.smile.AbstractSmilePSONReader.Entries;
import de.evoal.surrogate.smile.FrozenModelFiles;
import de.evoal.surrogate.smile.KernelConfigurations;
import de.evoal.surrogate.smile.KernelFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import smile.math.kernel.GaussianKernel;
import smile.math.kernel.MercerKernel;
import smile.regression.GaussianProcessRegression;

import java.io.File;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static de.evoal.surrogate.smile.gaussian.ForresterGaussianProcess.SIGMA;
import static de.evoal.surrogate.smile.gaussian.ForresterGaussianProcess.fit;

/**
 * A Gaussian process predicts the same after storing and restoring its regression.
 */
public class GaussianProcessPSONReaderTest {
    @Nested
    @DisplayName("given a Gaussian process with fitted hyperparameters")
    class FittedHyperparameters {
        private final GaussianProcessRegression<double[]> fitted = fit(100);

        @Test
        public void fittingChangesTheKernel() {
            // when / then
            Assertions.assertNotEquals(SIGMA, fitted.kernel.hyperparameters()[0]);
        }

        @Test
        public void theRestoredRegressionHasTheFittedKernel() {
            // when
            final Map<String, Object> stored = GaussianProcessPSONWriter.toConfiguration(fitted);
            final GaussianProcessRegression<double[]> restored = restore(stored);

            // then
            Assertions.assertArrayEquals(fitted.kernel.hyperparameters(), restored.kernel.hyperparameters());
        }

        @Test
        public void theRestoredRegressionPredictsTheSame() {
            // when
            final Map<String, Object> stored = GaussianProcessPSONWriter.toConfiguration(fitted);
            final GaussianProcessRegression<double[]> restored = restore(stored);

            // then
            assertSamePredictions(fitted, restored);
        }

        @Test
        public void theRestoredRegressionHasTheLogMarginalLikelihood() {
            // when
            final Map<String, Object> stored = GaussianProcessPSONWriter.toConfiguration(fitted);
            final GaussianProcessRegression<double[]> restored = restore(stored);

            // then
            Assertions.assertEquals(fitted.L, restored.L);
        }

        @Test
        public void weightsStoredAsAColumnMatrixAreRead() {
            // given
            final Map<String, Object> configuration = new HashMap<>(GaussianProcessPSONWriter.toConfiguration(fitted));
            configuration.put(GaussianProcessPSONWriter.WEIGHTS, fitted.w);

            // when
            final GaussianProcessRegression<double[]> restored = restore(configuration);

            // then
            assertSamePredictions(fitted, restored);
        }
    }

    @Nested
    @DisplayName("given a model file without hyperparameters and log marginal likelihood")
    class OlderModelFile {
        private final GaussianProcessRegression<double[]> fitted = fit(0);

        private final Map<String, Object> configuration =
                new HashMap<>(GaussianProcessPSONWriter.toConfiguration(fitted));

        OlderModelFile() {
            configuration.remove(GaussianProcessPSONWriter.HYPERPARAMETERS);
            configuration.remove(GaussianProcessPSONWriter.LOG_MARGINAL_LIKELIHOOD);
        }

        @Test
        public void theConfiguredKernelIsUsed() {
            // when
            final GaussianProcessRegression<double[]> restored = restore(configuration);

            // then
            Assertions.assertArrayEquals(new double[] {SIGMA}, restored.kernel.hyperparameters());
            assertSamePredictions(fitted, restored);
        }

        @Test
        public void theLogMarginalLikelihoodIsUnknown() {
            // when / then
            Assertions.assertTrue(Double.isNaN(restore(configuration).L));
        }
    }

    @Nested
    @DisplayName("given a Gaussian process with any kernel of ml.dl")
    class EveryKernel {
        @ParameterizedTest(name = "{0}, {1} iterations")
        @MethodSource("de.evoal.surrogate.smile.gaussian.GaussianProcessPSONReaderTest#kernelsAndIterations")
        public void theRestoredRegressionKeepsTheKernelAndPredictsTheSame(final String type, final int iterations) {
            // given
            final Map<String, Object> kernel = KernelConfigurations.EVERY_KERNEL.get(type);
            final MercerKernel<double[]> configured = KernelFactory.toKernel(kernel);
            final GaussianProcessRegression<double[]> fitted = fitAsTheLearner(configured, iterations);
            final Map<String, Object> stored = GaussianProcessPSONWriter.toConfiguration(fitted);

            // when
            final GaussianProcessRegression<double[]> restored =
                    GaussianProcessPSONReader.toRegression(configured, entries(stored));

            // then
            Assertions.assertEquals(configured.getClass(), fitted.kernel.getClass(), "the fit changed the kernel type");
            Assertions.assertEquals(fitted.kernel.getClass(), restored.kernel.getClass());
            Assertions.assertArrayEquals(fitted.kernel.hyperparameters(), restored.kernel.hyperparameters());
            assertSamePredictions(fitted, restored);
        }

        @ParameterizedTest(name = "{0} iterations")
        @ValueSource(ints = {0, 100})
        public void aHellingerKernelStaysHellinger(final int iterations) {
            // given
            final Map<String, Object> hellinger = KernelConfigurations.kernel("hellinger");
            final GaussianProcessRegression<double[]> fitted = fit(KernelFactory.toKernel(hellinger), iterations);
            final Map<String, Object> stored = GaussianProcessPSONWriter.toConfiguration(fitted);
            final MercerKernel<double[]> configured = KernelFactory.toKernel(hellinger);

            // when
            final GaussianProcessRegression<double[]> restored =
                    GaussianProcessPSONReader.toRegression(configured, entries(stored));

            // then: √(0.25 · 0.64) = 0.4, the linear kernel would give 0.16
            Assertions.assertEquals(0.4, fitted.kernel.k(new double[] {0.25}, new double[] {0.64}), 1e-12);
            Assertions.assertEquals(0.4, restored.kernel.k(new double[] {0.25}, new double[] {0.64}), 1e-12);
        }

        @ParameterizedTest(name = "{0} iterations")
        @ValueSource(ints = {0, 100})
        public void aHellingerKernelInsideASumStaysHellinger(final int iterations) {
            // given
            final Map<String, Object> sum = KernelConfigurations.EVERY_KERNEL.get("sum");
            final GaussianProcessRegression<double[]> fitted = fit(KernelFactory.toKernel(sum), iterations);
            final double sigma = fitted.kernel.hyperparameters()[0];

            // when
            final MercerKernel<double[]> configured = KernelFactory.toKernel(sum);
            final Map<String, Object> stored = GaussianProcessPSONWriter.toConfiguration(fitted);
            final GaussianProcessRegression<double[]> restored =
                    GaussianProcessPSONReader.toRegression(configured, entries(stored));

            // then: √(0.25 · 0.64) + exp(−(0.25 − 0.64)² / (2σ²))
            final double expected = 0.4 + Math.exp(-Math.pow(0.25 - 0.64, 2) / (2.0 * sigma * sigma));
            Assertions.assertEquals(expected, fitted.kernel.k(new double[] {0.25}, new double[] {0.64}), 1e-12);
            Assertions.assertEquals(expected, restored.kernel.k(new double[] {0.25}, new double[] {0.64}), 1e-12);
        }
    }

    @Nested
    @DisplayName("given a broken model file")
    class BrokenModelFile {
        private final FrozenModelFiles files = new FrozenModelFiles();
        private final PSONModelStorage storage = writtenInMemory();

        /**
         * Writes the Gaussian process of the Forrester function to a model file in memory, which names the file
         *   {@code broken.pson} in messages.
         */
        private PSONModelStorage writtenInMemory() {
            final Map<String, Object> parameters = new HashMap<>();
            parameters.put(KernelFactory.KERNEL_PARAMETER, KernelConfigurations.kernel("gaussian", "σ", SIGMA));
            final GaussianProcessFunction function = new GaussianProcessFunction(files.getInputs(),
                                                                                 files.getOutputs(), fit(0),
                                                                                 parameters);
            final File file = new File("broken.pson");
            final PSONModelStorage result = new PSONModelStorage().keepInMemory();
            result.setLocation(file.toURI())
                  .setSpaces(files.getInputs(), files.getOutputs());

            final GaussianProcessPSONWriter writer = new GaussianProcessPSONWriter();
            writer.setStorage(result);
            writer.store(function);

            return result;
        }

        @SuppressWarnings("unchecked")
        private Map<String, Object> model() {
            return (Map<String, Object>) storage.getConfiguration()
                                                .orElseThrow()
                                                .getState()
                                                .stream()
                                                .filter(parameter -> "model".equals(parameter.getName()))
                                                .findFirst()
                                                .orElseThrow()
                                                .getValue();
        }

        private String readError() {
            final GaussianProcessPSONReader reader = new GaussianProcessPSONReader();
            reader.setSpace(files.getInputs(), files.getOutputs());
            reader.setStorage(storage);

            final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class, reader::load);

            return thrown.getMessage();
        }

        @Test
        public void aFileWithoutTheModelNamesTheFileAndTheEntry() {
            // given
            storage.getConfiguration()
                   .orElseThrow()
                   .getState()
                   .removeIf(parameter -> "model".equals(parameter.getName()));

            // when
            final String message = readError();

            // then
            Assertions.assertTrue(message.contains("broken.pson'"), message);
            Assertions.assertTrue(message.contains("'model'"), message);
        }

        @Test
        public void aFileWithoutTheRegressionNamesTheFileAndThePath() {
            // given
            model().remove(GaussianProcessPSONWriter.REGRESSION);

            // when
            final String message = readError();

            // then
            Assertions.assertTrue(message.contains("broken.pson'"), message);
            Assertions.assertTrue(message.contains("'model/regression'"), message);
        }

        @Test
        @SuppressWarnings("unchecked")
        public void anEntryOfTheWrongTypeNamesTheFileAndThePath() {
            // given
            final Map<String, Object> regression =
                    (Map<String, Object>) model().get(GaussianProcessPSONWriter.REGRESSION);
            regression.put(GaussianProcessPSONWriter.NOISE, "no noise");

            // when
            final String message = readError();

            // then
            Assertions.assertTrue(message.contains("broken.pson'"), message);
            Assertions.assertTrue(message.contains("'model/regression/noise'"), message);
        }
    }

    /**
     * Fits as {@link GaussianProcessLearner#learn()} does: if fitting the hyperparameters fails,
     *   e.g. for the hyperbolic tangent kernel, which is not positive semi-definite, the
     *   configured kernel is used.
     */
    private static GaussianProcessRegression<double[]> fitAsTheLearner(final MercerKernel<double[]> kernel,
                                                                       final int iterations) {
        try {
            return fit(kernel, iterations);
        } catch(final RuntimeException e) {
            if(iterations == 0) {
                throw e;
            }

            return fit(kernel, 0);
        }
    }

    static Stream<Arguments> kernelsAndIterations() {
        return KernelConfigurations.EVERY_KERNEL.keySet()
                                                .stream()
                                                .flatMap(type -> Stream.of(Arguments.of(type, 0),
                                                                           Arguments.of(type, 100)));
    }

    /**
     * @return The entries of a stored regression in a model in memory.
     */
    private static Entries entries(final Map<String, Object> regression) {
        return new Entries("model in memory", "model/regression", regression);
    }

    private static GaussianProcessRegression<double[]> restore(final Map<String, Object> configuration) {
        final MercerKernel<double[]> configured = new GaussianKernel(SIGMA);
        return GaussianProcessPSONReader.toRegression(configured, entries(configuration));
    }

    /**
     * Compares the predictions and their standard deviations on a grid over [0, 1].
     */
    private static void assertSamePredictions(final GaussianProcessRegression<double[]> expected,
                                              final GaussianProcessRegression<double[]> actual) {
        for(int i = 0; i <= 100; ++i) {
            final double[] x = {i / 100.0};
            final double[] expectedEstimation = new double[2];
            final double[] actualEstimation = new double[2];

            expected.predict(x, expectedEstimation);
            actual.predict(x, actualEstimation);

            Assertions.assertEquals(expectedEstimation[0], actualEstimation[0], 1e-9, "prediction at " + x[0]);
            Assertions.assertEquals(expectedEstimation[1], actualEstimation[1], 1e-9, "standard deviation at " + x[0]);
        }
    }

    /**
     * The frozen Gaussian process of the example {@code training.gaussianprocess}: the Forrester function, a
     *   Gaussian kernel with σ 0.2 and 10 iterations of the fit of the hyperparameters (see {@link FrozenModelFiles}).
     */
    @Nested
    @DisplayName("given the frozen Gaussian process of revision 1")
    class FrozenModelFile {
        private final FrozenModelFiles files = new FrozenModelFiles();

        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(1, new GaussianProcessPSONReader().getFormatRevision());
        }

        @ParameterizedTest
        @CsvSource({
            "0.0, 2.837337894399861, 0.7750245006849555",
            "0.15, -0.9147692029750134, 0.6874674671441106",
            "0.45, 0.5651534802855318, 0.6872548366219059",
            "0.75, -2.283973123845027, 2.8054101136221496",
            "0.9, 6.0417858571687315, 0.7845180031008375",
            "1.0, 15.290263753181376, 0.7848963501652481"
        })
        public void itPredictsTheStoredMeansAndStandardDeviations(final double xValue, final double mean,
                                                                  final double standardDeviation)
                throws URISyntaxException {
            // given
            final GaussianProcessFunction function =
                    (GaussianProcessFunction) files.loadPson(new GaussianProcessPSONReader(),
                                                             "gaussian-process-revision-1.pson");

            // when
            final double prediction = files.predict(function, xValue);
            final TypedEObject input = files.at(xValue);
            final double deviation = function.standardDeviation(input, files.getY());

            // then
            FrozenModelFiles.assertClose(mean, prediction);
            FrozenModelFiles.assertClose(standardDeviation, deviation);
        }
    }
}
