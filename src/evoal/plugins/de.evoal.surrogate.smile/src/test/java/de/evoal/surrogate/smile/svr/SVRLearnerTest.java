package de.evoal.surrogate.smile.svr;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.slf4j.LoggerFactory;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.surrogate.smile.KernelConfigurations;
import de.evoal.surrogate.smile.ModelConfigurations;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * {@link SVRLearner} learns on the training rows as the preparation steps leave them, without a standardisation of
 *   its own: its support vectors are prepared training rows, a constant input needs no warning of its own, the
 *   constant-model warning compares ε with the prepared output, and a Hellinger kernel needs non-negative inputs.
 */
public class SVRLearnerTest {
    private static final Map<String, Object> GAUSSIAN = KernelConfigurations.kernel("gaussian", "σ", 1.0);

    private static final Map<String, Object> HELLINGER = KernelConfigurations.kernel("hellinger");

    private final EAttribute x0 = dataAttribute("x:0");
    private final EAttribute x1 = dataAttribute("x:1");
    private final EAttribute y = dataAttribute("y:0");
    private final Space space = space(x0, x1, y);
    private final Space inputs = space.subSpace(Stream.of(x0, x1));
    private final Space outputs = space.subSpace(Stream.of(y));

    private static EAttribute dataAttribute(final String name) {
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

    private TypedEObject row(final double first, final double second, final double output) {
        final TypedEObject row = space.newEObject();
        row.eSet(x0, first);
        row.eSet(x1, second);
        row.eSet(y, output);

        return row;
    }

    /**
     * Learns an SVR with ε 0.1, C 10 and the given kernel.
     */
    private KernelBasedSVRFunction learn(final Map<String, Object> kernel, final List<TypedEObject> rows) {
        return learn(0.1, kernel, rows);
    }

    private KernelBasedSVRFunction learn(final double epsilon, final Map<String, Object> kernel,
                                         final List<TypedEObject> rows) {
        final SVRLearner learner = new SVRLearner(epsilon, 10.0, 0.001, kernel);
        learner.setFeatureSpaces(inputs, outputs);
        rows.forEach(learner::add);
        learner.learn();

        return (KernelBasedSVRFunction) learner.toFunction();
    }

    private double predict(final KernelBasedSVRFunction function, final double first, final double second) {
        final TypedEObject input = space.newEObject();
        input.eSet(x0, first);
        input.eSet(x1, second);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output.eGetAsDouble(y);
    }

    private static void assertFinite(final double value) {
        Assertions.assertTrue(Double.isFinite(value), "not finite: " + value);
    }

    /**
     * Runs the action and collects the warnings that {@link SVRLearner} logs meanwhile.
     */
    private static <T> Logged<T> logged(final Supplier<T> action) {
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        final Logger logger = (Logger) LoggerFactory.getLogger(SVRLearner.class);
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
    @DisplayName("given prepared training rows")
    class PreparedRows {
        /**
         * y:0 = x:0² + x:1 on a grid of z-scored values.
         */
        private final List<TypedEObject> rows = List.of(
                row(-1.5, -1.0, 1.25), row(-0.5, -1.0, -0.75), row(0.5, -1.0, -0.75), row(1.5, -1.0, 1.25),
                row(-1.5, 1.0, 3.25), row(-0.5, 1.0, 1.25), row(0.5, 1.0, 1.25), row(1.5, 1.0, 3.25));

        private final KernelBasedSVRFunction function = learn(GAUSSIAN, rows);

        @Test
        public void everySupportVectorIsATrainingRow() {
            // given
            final List<List<Double>> trainingInputs = rows.stream()
                                                          .map(row -> List.of(row.eGetAsDouble(x0),
                                                                              row.eGetAsDouble(x1)))
                                                          .toList();

            // when
            final double[][] vectors = function.getRegression().vectors();

            // then
            Assertions.assertTrue(vectors.length > 0);
            for(final double[] vector : vectors) {
                final List<Double> asList = Arrays.stream(vector).boxed().toList();
                final boolean isTrainingRow = trainingInputs.contains(asList);
                Assertions.assertTrue(isTrainingRow, "not a training row: " + asList);
            }
        }

        @Test
        public void thePredictionIsTheKernelMachineOnTheInputAsItIs() {
            // given
            final double[] point = {0.25, -0.5};
            final double expected = function.getRegression().predict(point);

            // when
            final double prediction = predict(function, 0.25, -0.5);

            // then
            Assertions.assertEquals(expected, prediction);
        }
    }

    @Nested
    @DisplayName("given a constant input")
    class ConstantInput {
        /**
         * x:1 is 3 in every row, y:0 = x:0².
         */
        private final List<TypedEObject> rows = List.of(
                row(-2.0, 3.0, 4.0), row(-1.0, 3.0, 1.0), row(0.0, 3.0, 0.0), row(1.0, 3.0, 1.0), row(2.0, 3.0, 4.0));

        private final Logged<KernelBasedSVRFunction> learned = logged(() -> learn(GAUSSIAN, rows));

        @Test
        public void thePredictionsAreFinite() {
            // when
            final double atTheRows = predict(learned.result(), 0.0, 3.0);
            final double between = predict(learned.result(), 1.5, 3.0);
            final double beside = predict(learned.result(), 1.5, 4.0);

            // then
            assertFinite(atTheRows);
            assertFinite(between);
            assertFinite(beside);
        }

        @Test
        public void theOtherInputStillDecides() {
            // when
            final double atTheMinimum = predict(learned.result(), 0.0, 3.0);
            final double atTheBorder = predict(learned.result(), 2.0, 3.0);

            // then
            Assertions.assertTrue(atTheBorder > atTheMinimum);
        }

        @Test
        public void theLearnerWarnsOfNothing() {
            // when / then
            Assertions.assertEquals(List.of(), learned.warnings());
        }
    }

    @Nested
    @DisplayName("given a single training row")
    class SingleRow {
        private final Logged<KernelBasedSVRFunction> learned = logged(() -> learn(GAUSSIAN,
                                                                                  List.of(row(1.0, 2.0, 5.0))));

        @Test
        public void thePredictionIsTheOutputOfTheRow() {
            // when
            final double atTheRow = predict(learned.result(), 1.0, 2.0);
            final double elsewhere = predict(learned.result(), 7.0, -3.0);

            // then
            Assertions.assertEquals(5.0, atTheRow, 1e-9);
            Assertions.assertEquals(5.0, elsewhere, 1e-9);
        }

        @Test
        public void theOnlyWarningIsTheConstantModel() {
            // when
            final List<String> warnings = learned.warnings();

            // then
            Assertions.assertEquals(1, warnings.size(), warnings::toString);
            final boolean namesTheConstantModel = warnings.getFirst().contains("the SVR model is constant");
            Assertions.assertTrue(namesTheConstantModel, warnings::toString);
        }
    }

    @Nested
    @DisplayName("given a constant output")
    class ConstantOutput {
        private final List<TypedEObject> rows = List.of(row(0.0, 0.0, 7.0), row(1.0, 0.0, 7.0), row(0.0, 1.0, 7.0),
                                                        row(1.0, 1.0, 7.0));

        private final Logged<KernelBasedSVRFunction> learned = logged(() -> learn(GAUSSIAN, rows));

        @Test
        public void thePredictionIsTheConstant() {
            // when
            final double inside = predict(learned.result(), 0.5, 0.5);
            final double outside = predict(learned.result(), 3.0, -2.0);

            // then
            Assertions.assertEquals(7.0, inside, 1e-9);
            Assertions.assertEquals(7.0, outside, 1e-9);
        }

        @Test
        public void theConstantModelWarningNamesThePreparedOutput() {
            // when
            final List<String> warnings = learned.warnings();

            // then
            Assertions.assertEquals(1, warnings.size(), warnings::toString);
            final boolean namesTheOutput = warnings.getFirst().contains("prepared training output 'y:0'");
            Assertions.assertTrue(namesTheOutput, warnings::toString);
        }
    }

    @Nested
    @DisplayName("given a prepared output with half range 20")
    class WideOutput {
        /**
         * y:0 in [−7.5, 32.5].
         */
        private final List<TypedEObject> rows = List.of(row(-1.5, -1.0, 12.5), row(-0.5, -1.0, -7.5),
                                                        row(0.5, 1.0, 12.5), row(1.5, 1.0, 32.5));

        @Test
        public void anEpsilonOfThreeGivesNoWarning() {
            // when
            final Logged<KernelBasedSVRFunction> learned = logged(() -> learn(3.0, GAUSSIAN, rows));

            // then
            Assertions.assertEquals(List.of(), learned.warnings());
        }

        @Test
        public void anEpsilonOfTwentyGivesTheWarning() {
            // when
            final Logged<KernelBasedSVRFunction> learned = logged(() -> learn(20.0, GAUSSIAN, rows));

            // then
            Assertions.assertEquals(1, learned.warnings().size(), learned.warnings()::toString);
        }
    }

    @Nested
    @DisplayName("given an ε and a prepared output with range [−1.5, 1.5]")
    class ConstantModelWarning {
        private static final double[] OUTPUT = {-1.5, -0.5, 0.5, 1.5};

        @Test
        public void anEpsilonBelowHalfTheRangeGivesNoWarning() {
            // when
            final boolean warns = SVRLearner.constantModelWarning(1.4, OUTPUT, "y").isPresent();

            // then
            Assertions.assertFalse(warns);
        }

        @Test
        public void anEpsilonOfAtLeastHalfTheRangeGivesAWarning() {
            // given
            final boolean warnsAtHalfTheRange = SVRLearner.constantModelWarning(1.5, OUTPUT, "y").isPresent();
            Assertions.assertTrue(warnsAtHalfTheRange);

            // when
            final String warning = SVRLearner.constantModelWarning(2.0, OUTPUT, "y").orElseThrow();

            // then
            Assertions.assertEquals("ε = 2.0 is at least half the range of the prepared training output 'y' (1.500, "
                                    + "values in [-1.500, 1.500]). Every training point lies in the ε-tube, so the "
                                    + "SVR model is constant.", warning);
        }

        @Test
        public void noOutputGivesNoWarning() {
            // when
            final boolean warns = SVRLearner.constantModelWarning(1.0, new double[0], "y").isPresent();

            // then
            Assertions.assertFalse(warns);
        }
    }

    @Nested
    @DisplayName("given a Hellinger kernel")
    class Hellinger {
        /**
         * Non-negative inputs, y:0 = √x:0 + √x:1.
         */
        private final List<TypedEObject> rows = List.of(row(0.0, 1.0, 1.0), row(1.0, 0.0, 1.0), row(1.0, 4.0, 3.0),
                                                        row(4.0, 1.0, 3.0), row(4.0, 4.0, 4.0));

        @Test
        public void nonNegativeInputsTrain() {
            // given
            final KernelBasedSVRFunction function = learn(HELLINGER, rows);

            // when
            final double prediction = predict(function, 2.0, 2.0);

            // then
            assertFinite(prediction);
        }

        @Test
        public void aNegativeTrainingInputNamesTheFeatureAndTheRow() {
            // given
            final List<TypedEObject> negative = List.of(row(0.0, 1.0, 1.0), row(1.0, -0.5, 1.0));

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> learn(HELLINGER, negative));

            // then
            Assertions.assertEquals("The Hellinger kernel of the SVR needs non-negative inputs, but the input 'x:1' "
                                    + "of training row 2 is -0.5 after the preparation steps.", error.getMessage());
        }

        @Test
        public void aNegativePredictionInputNamesTheInput() {
            // given
            final KernelBasedSVRFunction function = learn(HELLINGER, rows);

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> predict(function, -1.0, 2.0));

            // then
            Assertions.assertEquals("The Hellinger kernel of the SVR needs non-negative inputs, but the input 'x:0' "
                                    + "is -1.0 after the preparation steps. The search space must keep the prepared "
                                    + "inputs non-negative.", error.getMessage());
        }
    }

    @Nested
    @DisplayName("given the model of a machine-learning file with a Hellinger kernel")
    class HellingerModelFile {
        private final EAttribute input = dataAttribute("x:0");
        private final EAttribute output = dataAttribute("y:0");
        private final Space data = space(input, output);

        /**
         * Non-negative inputs on [0, 4] in steps of 0.25, y:0 = √x:0.
         */
        private List<TypedEObject> rows() {
            return Stream.iterate(0.0, value -> value <= 4.0, value -> value + 0.25)
                         .map(value -> {
                             final TypedEObject row = data.newEObject();
                             row.eSet(input, value);
                             row.eSet(output, Math.sqrt(value));

                             return row;
                         })
                         .toList();
        }

        @ParameterizedTest
        @ValueSource(strings = {"svr-hellinger.mll", "svr-sum-hellinger.mll"})
        public void itTrains(final String file) throws InitializationException {
            // given
            final EObject configuration = ModelConfigurations.modelOf("de/evoal/surrogate/smile/kernels/" + file);
            final Space inputSpace = data.subSpace(Stream.of(input));
            final Space outputSpace = data.subSpace(Stream.of(output));
            final SVRLearner learner = new SVRLearner();
            ModelConfigurations.inject(learner);
            learner.setFeatureSpaces(inputSpace, outputSpace);
            learner.init(configuration);
            rows().forEach(learner::add);

            // when
            learner.learn();

            // then
            final KernelBasedSVRFunction function = (KernelBasedSVRFunction) learner.toFunction();
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(input, 2.25);
            final TypedEObject predicted = data.newEObject();
            function.apply(candidate, predicted);
            final double prediction = predicted.eGetAsDouble(output);
            assertFinite(prediction);
        }
    }
}
