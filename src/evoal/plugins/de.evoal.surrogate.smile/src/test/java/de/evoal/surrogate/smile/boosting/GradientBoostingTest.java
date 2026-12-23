package de.evoal.surrogate.smile.boosting;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.ToLongFunction;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mockito;

import smile.base.cart.InternalNode;
import smile.base.cart.LeafNode;
import smile.base.cart.Loss;
import smile.base.cart.Node;
import smile.base.cart.OrdinalNode;
import smile.data.DataFrame;
import smile.data.Tuple;
import smile.data.formula.Formula;
import smile.data.type.StructType;
import smile.math.MathEx;
import smile.regression.GradientTreeBoost;
import smile.regression.RegressionTree;

import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.function.PredictionInterval.Interval;
import de.evoal.surrogate.api.io.onnx.AbstractONNXReader;
import de.evoal.surrogate.api.io.onnx.IntervalONNXFunction;
import de.evoal.surrogate.api.io.onnx.ONNXFunction;
import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;
import de.evoal.surrogate.smile.boosting.GradientBoostingLearner.Settings;

/**
 * The 'gradient-boosting' surrogate (#349): fitting, the prediction interval and the ONNX file.
 */
public class GradientBoostingTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();
    static {
        PACKAGE.setName("test");
        PACKAGE.setNsURI("http://www.evoal.de/test/gradient-boosting");
    }

    /**
     * The relative tolerance of the stored model: ONNX Runtime sums the leaf weights in another
     *   order than Smile.
     */
    private static final double TOLERANCE = 1e-12;

    private static final ToLongFunction<String> SEEDS = RandomService.withSeed(42)::seedFor;

    @TempDir
    Path folder;

    private EAttribute x0;
    private EAttribute x1;
    private EAttribute y;
    private EAttribute lower;
    private EAttribute upper;
    private Space input;
    private Space output;

    @BeforeEach
    void setUp() {
        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        data.setName("data" + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(data);
        x0 = attribute(data, "x:0");
        x1 = attribute(data, "x:1");
        y = attribute(data, "y:0");
        lower = attribute(data, "y:0" + IntervalONNXFunction.LOWER);
        upper = attribute(data, "y:0" + IntervalONNXFunction.UPPER);

        final Space space = new Space(data);
        input = space.subSpace(List.of(x0, x1));
        output = space.subSpace(List.of(y));
    }

    private static EAttribute attribute(final EClass type, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        type.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    /**
     * Training data: x uniform in [0, 1]², y = sin(2π·x0) + x1 with normal noise whose standard
     *   deviation 0.05 + 0.5·x0 grows with x0.
     */
    private record Data(double[][] sources, double[] targets) {
        static Data of(final int rows, final long seed) {
            final SplittableRandom random = new SplittableRandom(seed);
            final double[][] sources = new double[rows][];
            final double[] targets = new double[rows];
            for(int i = 0; i < rows; ++i) {
                sources[i] = new double[] {random.nextDouble(), random.nextDouble()};
                targets[i] = mean(sources[i]) + noise(random) * (0.05 + 0.5 * sources[i][0]);
            }

            return new Data(sources, targets);
        }

        static double mean(final double[] point) {
            return Math.sin(2 * Math.PI * point[0]) + point[1];
        }

        /**
         * @return A standard normal number (Box–Muller).
         */
        private static double noise(final SplittableRandom random) {
            return Math.sqrt(-2 * Math.log(1 - random.nextDouble())) * Math.cos(2 * Math.PI * random.nextDouble());
        }
    }

    private static Settings settings(final boolean median, final double samplingFraction, final boolean sharedRows) {
        return new Settings(median, 50, 0.1, 6, 16, 5, samplingFraction, sharedRows, 0.8);
    }

    private GradientBoostingFunction fit(final Data data, final Settings settings, final ToLongFunction<String> seeds) {
        return GradientBoostingLearner.fit(input, output, data.sources(), data.targets(), settings, seeds);
    }

    private TypedEObject at(final double[] point) {
        final TypedEObject in = input.newEObject();
        in.eSet(x0, point[0]);
        in.eSet(x1, point[1]);

        return in;
    }

    /**
     * Stores the model as ONNX file and loads the file with the given output features.
     */
    private ONNXModelStorage storeAndLoad(final GradientBoostingFunction function, final Space outputs) {
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        final SurrogateModelTransformer transformer = Mockito.mock(SurrogateModelTransformer.class);
        Mockito.when(transformer.setSpace(Mockito.any())).thenReturn(transformer);

        final File file = folder.resolve("model.onnx").toFile();
        final ONNXModelStorage storage = new ONNXModelStorage(loader, transformer);
        storage.setLocation(file.toURI()).setSpaces(input, output);
        final GradientBoostingONNXWriter writer = new GradientBoostingONNXWriter();
        writer.setStorage(storage);
        writer.store(function);

        final ONNXModelStorage loaded = new ONNXModelStorage(loader, transformer);
        loaded.setLocation(file.toURI()).setSpaces(input, outputs);

        return loaded;
    }

    /**
     * @return The function of the stored model whose outputs are the three outputs of the
     *   graph, before the rearrangement.
     */
    private ONNXFunction unarranged(final GradientBoostingFunction function) {
        final Space outputs = input.merge(output).subSpace(List.of(y, lower, upper));
        final AbstractONNXReader reader = new AbstractONNXReader() {
        };
        reader.setStorage(storeAndLoad(function, outputs));
        reader.setSpace(input, outputs);

        return reader.load();
    }

    /**
     * @return Random points in [-0.5, 1.5]² (also outside the training data) and, for every split
     *   of the three models, a point exactly on its split value.
     */
    private static List<double[]> testPoints(final GradientBoostingFunction function, final int random) {
        final SplittableRandom generator = new SplittableRandom(7);
        final List<double[]> points = new ArrayList<>();
        for(int i = 0; i < random; ++i) {
            points.add(new double[] {generator.nextDouble(-0.5, 1.5), generator.nextDouble(-0.5, 1.5)});
        }

        final List<GradientTreeBoost> models = List.of(function.getPrediction(), function.getLower(),
                                                       function.getUpper());
        for(final GradientTreeBoost model : models) {
            for(final RegressionTree tree : model.trees()) {
                addSplitPoints(tree.root(), generator, points);
            }
        }

        return points;
    }

    private static void addSplitPoints(final Node node, final SplittableRandom generator, final List<double[]> points) {
        if(node instanceof OrdinalNode ordinal) {
            final double[] point = {generator.nextDouble(), generator.nextDouble()};
            point[ordinal.feature()] = SmileInternals.splitValue(ordinal);
            points.add(point);
        }

        if(node instanceof InternalNode internal) {
            addSplitPoints(internal.trueChild(), generator, points);
            addSplitPoints(internal.falseChild(), generator, points);
        }
    }

    private static void assertClose(final double expected, final double actual, final String what) {
        final double largest = Math.max(Math.abs(expected), Math.abs(actual));
        final double scale = Math.max(1.0, largest);
        final double difference = Math.abs(expected - actual);

        Assertions.assertTrue(difference <= TOLERANCE * scale, what + ": expected " + expected + ", got " + actual);
    }

    /**
     * @return Whether both models predict the same three values at the point, before the rearrangement.
     */
    private static boolean samePredictions(final GradientBoostingFunction first,
                                           final GradientBoostingFunction second, final double[] point) {
        final double[] firstValues = first.predictUnarranged(point);
        final double[] secondValues = second.predictUnarranged(point);

        return Arrays.equals(firstValues, secondValues);
    }

    @Nested
    @DisplayName("given a model stored as ONNX file")
    class StoredModel {
        @Test
        public void theStoredModelComputesTheThreeModels() {
            // given
            final GradientBoostingFunction function = fit(Data.of(300, 1), settings(false, 0.7, true), SEEDS);

            // when
            final ONNXFunction stored = unarranged(function);

            // then
            final List<double[]> points = testPoints(function, 500);
            Assertions.assertTrue(points.size() > 1000, "points on split values: " + points.size());
            for(final double[] point : points) {
                final double[] expected = function.predictUnarranged(point);
                final TypedEObject out = stored.getOutput().newEObject();
                final TypedEObject in = at(point);
                stored.apply(in, out);

                final String where = " at " + point[0] + ", " + point[1];
                assertClose(expected[0], out.eGetAsDouble(y), "prediction" + where);
                assertClose(expected[1], out.eGetAsDouble(lower), "lower bound" + where);
                assertClose(expected[2], out.eGetAsDouble(upper), "upper bound" + where);
            }
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        public void theReaderGivesTheModelWithItsInterval(final boolean median) {
            // given
            final GradientBoostingFunction function = fit(Data.of(300, 2), settings(median, 0.7, true), SEEDS);
            final ONNXModelStorage storage = storeAndLoad(function, output);
            final GradientBoostingONNXReader reader = new GradientBoostingONNXReader();
            reader.setStorage(storage);
            reader.setSpace(input, output);

            // when
            final ONNXFunction loaded = reader.load();

            // then
            final IntervalONNXFunction interval = Assertions.assertInstanceOf(IntervalONNXFunction.class, loaded);
            Assertions.assertEquals(GradientBoostingFunction.MODEL_NAME, loaded.getModelName());
            Assertions.assertEquals(0.8, interval.coverage(y));
            for(final double[] point : testPoints(function, 200)) {
                final TypedEObject in = at(point);
                final TypedEObject expected = output.newEObject();
                function.apply(in, expected);
                final TypedEObject actual = output.newEObject();
                loaded.apply(in, actual);
                final Interval expectedInterval = function.interval(in, y);
                final Interval actualInterval = interval.interval(in, y);

                assertClose(expected.eGetAsDouble(y), actual.eGetAsDouble(y), "prediction");
                assertClose(expectedInterval.lower(), actualInterval.lower(), "lower bound");
                assertClose(expectedInterval.upper(), actualInterval.upper(), "upper bound");
            }
        }

        @Test
        public void treesThatAreASingleLeafAreStored() {
            // given: constant data, so no split improves a tree
            final double[][] sources = new double[50][];
            final double[] targets = new double[50];
            for(int i = 0; i < sources.length; ++i) {
                sources[i] = new double[] {i / 50.0, (i % 7) / 7.0};
                targets[i] = 3.0;
            }
            final Settings settings = new Settings(true, 5, 0.1, 2, 2, 1, 1.0, true, 0.8);
            final GradientBoostingFunction function = GradientBoostingLearner.fit(input, output, sources, targets,
                                                                                  settings, SEEDS);
            final Node root = function.getPrediction().trees()[0].root();
            Assertions.assertInstanceOf(LeafNode.class, root);

            // when
            final ONNXFunction stored = unarranged(function);

            // then
            final List<double[]> points = List.of(new double[] {0.0, 0.0}, new double[] {-1.0, 2.0},
                                                  new double[] {0.5, 0.5});
            for(final double[] point : points) {
                final TypedEObject out = stored.getOutput().newEObject();
                final TypedEObject in = at(point);
                stored.apply(in, out);

                Assertions.assertEquals(3.0, out.eGetAsDouble(y), 1e-12);
                Assertions.assertEquals(3.0, out.eGetAsDouble(lower), 1e-12);
                Assertions.assertEquals(3.0, out.eGetAsDouble(upper), 1e-12);
            }
        }
    }

    @Nested
    @DisplayName("given the prediction interval")
    class PredictionInterval {
        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        public void theIntervalHoldsTheCoverageAndFollowsTheNoise(final boolean sharedRows) {
            // given
            final Settings settings = new Settings(true, 200, 0.05, 4, 8, 20, 0.7, sharedRows, 0.8);
            final GradientBoostingFunction function = fit(Data.of(2000, 3), settings, SEEDS);
            final Data test = Data.of(2000, 4);

            // when
            int inside = 0;
            double narrow = 0.0;
            int narrowCount = 0;
            double wide = 0.0;
            int wideCount = 0;
            for(int i = 0; i < test.targets().length; ++i) {
                final double[] point = test.sources()[i];
                final TypedEObject in = at(point);
                final Interval interval = function.interval(in, y);
                final double target = test.targets()[i];
                final boolean isInside = interval.lower() <= target && target <= interval.upper();
                if(isInside) {
                    inside += 1;
                }
                if(point[0] < 0.2) {
                    narrow += interval.width();
                    narrowCount += 1;
                } else if(point[0] > 0.8) {
                    wide += interval.width();
                    wideCount += 1;
                }
            }

            // then: the noise at x0 > 0.8 is more than 4 times the noise at x0 < 0.2
            final double share = inside / (double) test.targets().length;
            final double narrowWidth = narrow / narrowCount;
            final double wideWidth = wide / wideCount;
            Assertions.assertEquals(0.8, share, 0.05, "share of the test rows in the interval");
            Assertions.assertTrue(wideWidth > 2 * narrowWidth,
                                  "mean width " + narrowWidth + " at x0 < 0.2, " + wideWidth + " at x0 > 0.8");
        }

        @Test
        public void theMedianLiesInTheInterval() {
            // given
            final GradientBoostingFunction function = fit(Data.of(300, 5), settings(true, 0.7, true), SEEDS);

            // when / then
            for(final double[] point : testPoints(function, 500)) {
                final TypedEObject in = at(point);
                final TypedEObject out = output.newEObject();
                function.apply(in, out);
                final Interval interval = function.interval(in, y);
                final double median = out.eGetAsDouble(y);

                Assertions.assertTrue(interval.lower() <= median && median <= interval.upper());
            }
        }
    }

    @Nested
    @DisplayName("given the seeds of the fits")
    class Seeds {
        @Test
        public void theMeanIsALeastSquaresModelWithTheSameAttributesAndSeed() {
            // given
            final Data data = Data.of(300, 6);
            final GradientBoostingFunction function = fit(data, settings(false, 0.7, true), SEEDS);

            // when: Smile's least-squares model, fitted directly
            final double[][] rows = new double[data.targets().length][];
            for(int i = 0; i < rows.length; ++i) {
                rows[i] = new double[] {data.sources()[i][0], data.sources()[i][1], data.targets()[i]};
            }
            final long seed = SEEDS.applyAsLong("");
            MathEx.setSeed(seed);
            final Formula formula = Formula.lhs("y");
            final DataFrame frame = DataFrame.of(rows, "x0", "x1", "y");
            final Loss loss = Loss.ls();
            final GradientTreeBoost.Options options = new GradientTreeBoost.Options(loss, 50, 6, 16, 5, 0.1, 0.7,
                                                                                    null, null);
            final GradientTreeBoost leastSquares = GradientTreeBoost.fit(formula, frame, options);

            // then
            final StructType schema = GradientBoostingFunction.schemaOf(2);
            for(final double[] point : testPoints(function, 200)) {
                final TypedEObject in = at(point);
                final TypedEObject out = output.newEObject();
                function.apply(in, out);
                final Tuple tuple = Tuple.of(schema, point);

                Assertions.assertEquals(leastSquares.predict(tuple), out.eGetAsDouble(y));
            }
        }

        @Test
        public void theSameSeedGivesTheSameModelAndAnotherSeedAnotherOne() {
            // given
            final Data data = Data.of(300, 8);
            final Settings settings = settings(true, 0.7, true);
            final ToLongFunction<String> otherSeeds = RandomService.withSeed(43)::seedFor;

            // when
            final GradientBoostingFunction first = fit(data, settings, SEEDS);
            final GradientBoostingFunction second = fit(data, settings, SEEDS);
            final GradientBoostingFunction other = fit(data, settings, otherSeeds);

            // then
            final List<double[]> points = testPoints(first, 200);
            Assertions.assertTrue(points.stream().allMatch(p -> samePredictions(first, second, p)));
            Assertions.assertFalse(points.stream().allMatch(p -> samePredictions(first, other, p)));
        }
    }

    @Nested
    @DisplayName("given shared or independent rows")
    class RowSampling {
        @Test
        public void sharedRowsUseOneStreamForTheThreeModelsAndIndependentRowsOneEach() {
            // given
            final Settings shared = settings(true, 0.7, true);
            final Settings independent = settings(true, 0.7, false);

            // when
            final List<String> sharedStreams = List.of(GradientBoostingLearner.streamOf(shared, "prediction"),
                                                       GradientBoostingLearner.streamOf(shared, "lower"),
                                                       GradientBoostingLearner.streamOf(shared, "upper"));
            final List<String> independentStreams =
                    List.of(GradientBoostingLearner.streamOf(independent, "prediction"),
                            GradientBoostingLearner.streamOf(independent, "lower"),
                            GradientBoostingLearner.streamOf(independent, "upper"));

            // then
            Assertions.assertEquals(List.of("", "", ""), sharedStreams);
            Assertions.assertEquals(List.of("/prediction", "/lower", "/upper"), independentStreams);
        }

        @Test
        public void sharedAndIndependentRowsDifferOnlyWithASamplingFractionBelowOne() {
            // given
            final Data data = Data.of(300, 9);

            // when
            final GradientBoostingFunction sharedSample = fit(data, settings(true, 0.7, true), SEEDS);
            final GradientBoostingFunction independentSample = fit(data, settings(true, 0.7, false), SEEDS);
            final GradientBoostingFunction sharedAll = fit(data, settings(true, 1.0, true), SEEDS);
            final GradientBoostingFunction independentAll = fit(data, settings(true, 1.0, false), SEEDS);

            // then
            final List<double[]> points = testPoints(sharedSample, 200);
            Assertions.assertFalse(points.stream().allMatch(p -> samePredictions(sharedSample, independentSample, p)));
            Assertions.assertTrue(points.stream().allMatch(p -> samePredictions(sharedAll, independentAll, p)));
        }
    }

    @Nested
    @DisplayName("given the outputs of the model")
    class Outputs {
        @Test
        public void theOutputMustBeASingleFeature() {
            // given
            final Space outputs = input.merge(output).subSpace(List.<EStructuralFeature>of(y, lower));

            // when / then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new GradientBoostingFunction(input, outputs, null, null, null, 0.1, 0.8,
                                                                       IntervalONNXFunction.MEAN));
        }
    }
}
