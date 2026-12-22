package de.evoal.surrogate.knn;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The predictions of {@link KNNFunction}: several inputs and outputs, the tie-breaking rules and
 *   k above the number of rows. The inputs that are not finite are checked by the step
 *   {@code 'model-prediction'} of surrogate.api.
 */
public class KNNFunctionTest {
    private final EAttribute x0 = realAttribute("x:0");
    private final EAttribute x1 = realAttribute("x:1");
    private final EAttribute y0 = realAttribute("y:0");
    private final EAttribute y1 = realAttribute("y:1");
    private final Space space = space(x0, x1, y0, y1);
    private final Space oneOutput = space.subSpace(Stream.of(y0));
    private final Space oneInput = space.subSpace(Stream.of(x0));
    private final Space twoOutputs = space.subSpace(Stream.of(y0, y1));
    private final Space twoInputs = space.subSpace(Stream.of(x0, x1));

    private KNNFunction function(final Space inputs, final Space outputs, final List<TypedEObject> rows, final int k,
                                 final TieBreaking rule) {
        final TieNumbers numbers = rule == TieBreaking.RANDOMISATION
                                   ? TieNumbers.draw(rows.size(), RandomService.withSeed(42).random("test"))
                                   : null;

        return function(inputs, outputs, rows, k, rule, numbers);
    }

    private KNNFunction function(final Space inputs, final Space outputs, final List<TypedEObject> rows, final int k,
                                 final TieBreaking rule, final TieNumbers numbers) {
        final double[][] inputValues = valuesOf(rows, inputs);
        final double[][] outputValues = valuesOf(rows, outputs);

        return new KNNFunction(inputs, outputs, inputValues, outputValues, k, rule, numbers);
    }

    private TypedEObject predict(final KNNFunction function, final double x) {
        final TypedEObject input = space.newEObject();
        input.eSet(x0, x);
        input.eSet(x1, 0.0);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output;
    }

    private static EAttribute realAttribute(final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(EcorePackage.Literals.EDOUBLE);

        return feature;
    }

    /**
     * @return A row with x:0 and y:0.
     */
    private TypedEObject row(final double x, final double y) {
        final TypedEObject row = space.newEObject();
        row.eSet(x0, x);
        row.eSet(y0, y);

        return row;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private List<TypedEObject> threeRows() {
        return List.of(row(0.0, 10.0), row(1.0, 20.0), row(5.0, 90.0));
    }

    /**
     * @return One array per row with the values of the features in the order of the space.
     */
    private static double[][] valuesOf(final List<TypedEObject> rows, final Space features) {
        return rows.stream()
                   .map(row -> features.stream()
                                       .mapToDouble(row::eGetAsDouble)
                                       .toArray())
                   .toArray(double[][]::new);
    }

    @Nested
    @DisplayName("given a 2-nearest-neighbour function on three training rows")
    class TwoNearestNeighbours {
        private final KNNFunction function = function(oneInput, oneOutput, threeRows(), 2, TieBreaking.STONE);

        @Test
        public void thePredictionIsTheMeanOfTheTwoNearestRows() {
            // when / then
            Assertions.assertEquals(15.0, predict(function, 0.2).eGetAsDouble(y0));
        }

        @Test
        public void theInputIsNotChanged() {
            // given
            final TypedEObject input = row(0.2, 99.0);

            // when
            function.apply(input, space.newEObject());

            // then
            Assertions.assertEquals(99.0, input.eGetAsDouble(y0));
        }

        @Test
        public void itIsThreadSafe() {
            // when / then
            Assertions.assertTrue(function.isThreadSafe());
        }

        @Test
        public void predictionsInParallelEqualTheSequentialOnes() throws Exception {
            // given
            final List<Double> inputs = IntStream.range(0, 1000)
                                                 .mapToObj(i -> i / 200.0)
                                                 .toList();
            final List<Double> sequential = inputs.stream().map(this::predictY).toList();

            // when
            ConcurrentEClassAccess.prepare(space.getEClass());
            final List<Callable<Double>> tasks = inputs.stream()
                                                       .<Callable<Double>>map(input -> () -> predictY(input))
                                                       .toList();
            final List<Double> parallel = new ArrayList<>();
            try(final ExecutorService threads = Executors.newFixedThreadPool(8)) {
                for(final Future<Double> future : threads.invokeAll(tasks)) {
                    parallel.add(future.get());
                }
            }

            // then
            Assertions.assertEquals(sequential, parallel);
        }

        private double predictY(final double x) {
            return predict(function, x).eGetAsDouble(y0);
        }
    }

    @Nested
    @DisplayName("given two outputs")
    class TwoOutputs {
        private final List<TypedEObject> rows = List.of(rowWithTwoOutputs(0.0, 10.0, -1.0),
                                                        rowWithTwoOutputs(1.0, 20.0, -2.0),
                                                        rowWithTwoOutputs(5.0, 90.0, -9.0));

        private TypedEObject rowWithTwoOutputs(final double x, final double first, final double second) {
            final TypedEObject row = row(x, first);
            row.eSet(y1, second);

            return row;
        }

        @Test
        public void eachOutputIsTheMeanOfTheSameNeighbours() {
            // when
            final TypedEObject output = predict(function(oneInput, twoOutputs, rows, 2, TieBreaking.STONE), 0.2);

            // then
            Assertions.assertEquals(15.0, output.eGetAsDouble(y0));
            Assertions.assertEquals(-1.5, output.eGetAsDouble(y1));
        }

        @Test
        public void bothOutputsAreSet() {
            // when
            final TypedEObject output = predict(function(oneInput, twoOutputs, rows, 1, TieBreaking.STONE), 4.0);

            // then
            Assertions.assertTrue(output.eIsSet(y0));
            Assertions.assertTrue(output.eIsSet(y1));
            Assertions.assertEquals(-9.0, output.eGetAsDouble(y1));
        }
    }

    @Nested
    @DisplayName("given two inputs")
    class TwoInputs {
        @Test
        public void theDistanceIsEuclidean() {
            // given: from (0, 0), row a lies at Euclidean 3 and Manhattan 3, row b at Euclidean 2.83 and Manhattan 4
            final TypedEObject a = row(3.0, 1.0);
            a.eSet(x1, 0.0);
            final TypedEObject b = row(2.0, 2.0);
            b.eSet(x1, 2.0);

            // when
            final KNNFunction function = function(twoInputs, oneOutput, List.of(a, b), 1, TieBreaking.STONE);
            final TypedEObject output = predict(function, 0.0);

            // then
            Assertions.assertEquals(2.0, output.eGetAsDouble(y0));
        }
    }

    @Nested
    @DisplayName("given k = 2, one row nearer than the 2nd distance and two rows tied at it")
    class TiedRows {
        // the query x = 0 has the row at 0 nearest, the rows at -1 and 1 tied, the row at 5 far
        private final TypedEObject nearest = row(0.0, 10.0);
        private final TypedEObject left = row(-1.0, 20.0);
        private final TypedEObject right = row(1.0, 40.0);
        private final TypedEObject far = row(5.0, 1000.0);

        private final List<TypedEObject> leftFirst = List.of(nearest, left, right, far);
        private final List<TypedEObject> rightFirst = List.of(far, right, left, nearest);

        private double predictY(final List<TypedEObject> rows, final TieBreaking rule) {
            final KNNFunction function = function(oneInput, oneOutput, rows, 2, rule);

            return predict(function, 0.0).eGetAsDouble(y0);
        }

        private double predictRandomised(final List<TypedEObject> rows, final TieNumbers numbers) {
            final KNNFunction function = function(oneInput, oneOutput, rows, 2, TieBreaking.RANDOMISATION, numbers);

            return predict(function, 0.0).eGetAsDouble(y0);
        }

        @Test
        public void stoneGivesTheNearerRowHalfTheWeightAndTheTiedRowsAQuarterEach() {
            // when / then
            Assertions.assertEquals((10.0 + (20.0 + 40.0) / 2.0) / 2.0, predictY(leftFirst, TieBreaking.STONE));
        }

        @Test
        public void allTiedAveragesTheNearerAndBothTiedRows() {
            // when / then
            Assertions.assertEquals((10.0 + 20.0 + 40.0) / 3.0, predictY(leftFirst, TieBreaking.ALL_TIED));
        }

        @Test
        public void byIndicesTakesTheTiedRowThatComesFirst() {
            // when / then
            Assertions.assertEquals(15.0, predictY(leftFirst, TieBreaking.BY_INDICES));
            Assertions.assertEquals(25.0, predictY(rightFirst, TieBreaking.BY_INDICES));
        }

        @Test
        public void randomisationTakesTheTiedRowWhoseNumberIsNearestToTheQueryNumber() {
            // given: z = 0.5, the left row (index 1) has |Z - z| = 0.4, the right row (index 2) 0.1
            final TieNumbers rightNearer = new TieNumbers(0.5, new double[] {0.0, 0.1, 0.6, 0.9});
            final TieNumbers leftNearer = new TieNumbers(0.5, new double[] {0.0, 0.45, 0.1, 0.9});

            // when
            final double withRightNearer = predictRandomised(leftFirst, rightNearer);
            final double withLeftNearer = predictRandomised(leftFirst, leftNearer);

            // then
            Assertions.assertEquals(25.0, withRightNearer);
            Assertions.assertEquals(15.0, withLeftNearer);
        }

        @Test
        public void randomisationBreaksEqualNumbersByIndex() {
            // given
            final TieNumbers equal = new TieNumbers(0.5, new double[] {0.0, 0.25, 0.75, 0.9});

            // when
            final double prediction = predictRandomised(leftFirst, equal);

            // then
            Assertions.assertEquals(15.0, prediction);
        }

        @Test
        public void randomisationFollowsTheNumbersNotTheRowOrder() {
            // given: the same numbers per row in both orders, the right row is nearer to z
            final TieNumbers forLeftFirst = new TieNumbers(0.5, new double[] {0.0, 0.1, 0.45, 0.9});
            final TieNumbers forRightFirst = new TieNumbers(0.5, new double[] {0.9, 0.45, 0.1, 0.0});

            // when
            final double withLeftFirst = predictRandomised(leftFirst, forLeftFirst);
            final double withRightFirst = predictRandomised(rightFirst, forRightFirst);

            // then
            Assertions.assertEquals(25.0, withLeftFirst);
            Assertions.assertEquals(25.0, withRightFirst);
        }

        @ParameterizedTest
        @EnumSource(value = TieBreaking.class, names = {"STONE", "ALL_TIED"})
        public void theOrderOfTheRowsDoesNotMatter(final TieBreaking rule) {
            // when / then
            Assertions.assertEquals(predictY(leftFirst, rule), predictY(rightFirst, rule));
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void withoutATieAllRulesGiveTheMeanOfTheKNearestRows(final TieBreaking rule) {
            // when: the query 0.4 has the rows at 0 and 1 nearest, without a tie
            final double prediction = predict(function(oneInput, oneOutput, leftFirst, 2, rule), 0.4).eGetAsDouble(y0);

            // then
            Assertions.assertEquals(25.0, prediction);
        }
    }

    /**
     * A squared distance of a difference of about 1.4e154 or more exceeds the range of a double, although every value
     *   is finite.
     */
    @Nested
    @DisplayName("given training rows and queries whose differences are about 1e200")
    class HugeDistances {
        private static final double SCALE = 1e200;

        /**
         * @return The rows of {@link TiedRows} with their inputs times the factor: the query 0 has the row at 0
         *   nearest and the rows at -factor and factor tied.
         */
        private List<TypedEObject> rows(final double factor) {
            return List.of(row(0.0, 10.0), row(-factor, 20.0), row(factor, 40.0), row(5.0 * factor, 1000.0));
        }

        private double predictY(final double factor, final TieBreaking rule, final double query) {
            final KNNFunction function = function(oneInput, oneOutput, rows(factor), 2, rule);
            final double x = query * factor;

            return predict(function, x).eGetAsDouble(y0);
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void eachRulePredictsAsForTheDataScaledDown(final TieBreaking rule) {
            // given: the query 3 is tied between the rows at 1 and 5
            final double[] queries = {0.0, 0.4, -0.7, 3.0, 10.0};

            for(final double query : queries) {
                // when
                final double huge = predictY(SCALE, rule, query);
                final double small = predictY(1.0, rule, query);

                // then
                final boolean finite = Double.isFinite(huge);
                final String context = rule + " at " + query + ": " + huge;
                Assertions.assertTrue(finite, context);
                Assertions.assertEquals(small, huge, context);
            }
        }

        @Test
        public void stoneCountsTheRowsAtTheSameHugeDistanceAsTied() {
            // when / then
            Assertions.assertEquals((10.0 + (20.0 + 40.0) / 2.0) / 2.0, predictY(SCALE, TieBreaking.STONE, 0.0));
        }

        @Test
        public void allTiedAveragesTheNearerAndBothRowsAtTheSameHugeDistance() {
            // when / then
            Assertions.assertEquals((10.0 + 20.0 + 40.0) / 3.0, predictY(SCALE, TieBreaking.ALL_TIED, 0.0));
        }

        @Test
        public void byIndicesTakesExactlyKRowsAtTheSameHugeDistance() {
            // when / then
            Assertions.assertEquals(15.0, predictY(SCALE, TieBreaking.BY_INDICES, 0.0));
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void aDifferenceBeyondTheLargestDoubleIsPredictedAsForTheDataScaledDown(final TieBreaking rule) {
            // given: the query at the row 1e308 has the row at 0 second nearest, and the difference to the row at
            // -1e308 is no double
            final double factor = 1e308;
            final List<TypedEObject> hugeRows = List.of(row(0.0, 10.0), row(-factor, 20.0), row(factor, 40.0));
            final List<TypedEObject> smallRows = List.of(row(0.0, 10.0), row(-1.0, 20.0), row(1.0, 40.0));
            final KNNFunction huge = function(oneInput, oneOutput, hugeRows, 2, rule);
            final KNNFunction small = function(oneInput, oneOutput, smallRows, 2, rule);

            // when
            final double hugePrediction = predict(huge, factor).eGetAsDouble(y0);
            final double smallPrediction = predict(small, 1.0).eGetAsDouble(y0);

            // then
            Assertions.assertEquals(25.0, smallPrediction);
            Assertions.assertEquals(smallPrediction, hugePrediction);
        }
    }

    @Nested
    @DisplayName("given two rows on a decimal grid whose distances to the query differ only by rounding")
    class RoundedTie {
        // x = 0.6 and 0.8 lie at the same distance 0.1 from the query 0.7, but in floating point
        // the squared distances differ in their last bits
        private final List<TypedEObject> rows = List.of(row(0.6, 10.0), row(0.8, 30.0));

        private double predictY(final TieBreaking rule) {
            final KNNFunction function = function(oneInput, oneOutput, rows, 1, rule);

            return predict(function, 0.7).eGetAsDouble(y0);
        }

        @Test
        public void theSquaredDistancesDifferInFloatingPoint() {
            // when
            final double left = (0.7 - 0.6) * (0.7 - 0.6);
            final double right = (0.7 - 0.8) * (0.7 - 0.8);

            // then
            Assertions.assertNotEquals(left, right);
            Assertions.assertTrue(KNNFunction.tied(left, right));
        }

        @Test
        public void stoneTakesTheMeanOfBothRows() {
            // when
            final double prediction = predictY(TieBreaking.STONE);

            // then
            Assertions.assertEquals(20.0, prediction);
        }

        @Test
        public void allTiedTakesTheMeanOfBothRows() {
            // when
            final double prediction = predictY(TieBreaking.ALL_TIED);

            // then
            Assertions.assertEquals(20.0, prediction);
        }

        @Test
        public void byIndicesTakesTheFirstRow() {
            // when
            final double prediction = predictY(TieBreaking.BY_INDICES);

            // then
            Assertions.assertEquals(10.0, prediction);
        }

        @Test
        public void distancesThatDifferByMoreThanTheToleranceAreNotTied() {
            // when
            final boolean tied = KNNFunction.tied(1.0, 1.0 + 1e-9);

            // then
            Assertions.assertFalse(tied);
        }
    }

    @Nested
    @DisplayName("given k above the number of training rows")
    class KAboveTheRows {
        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void everyPredictionIsTheMeanOfAllRows(final TieBreaking rule) {
            // given
            final KNNFunction function = function(oneInput, oneOutput, threeRows(), 7, rule);

            // when / then
            Assertions.assertEquals(40.0, predict(function, 0.0).eGetAsDouble(y0));
            Assertions.assertEquals(40.0, predict(function, 9.0).eGetAsDouble(y0));
        }
    }

    @Nested
    @DisplayName("given an invalid configuration")
    class InvalidConfiguration {
        @Test
        public void kBelowOneIsRejected() {
            // when / then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> function(oneInput, oneOutput, List.of(row(0.0, 10.0)), 0, TieBreaking.STONE));
        }

        @Test
        public void randomisationWithoutNumbersIsRejected() {
            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> function(oneInput, oneOutput, List.of(row(0.0, 10.0)), 1, TieBreaking.RANDOMISATION, null));

            // then
            Assertions.assertTrue(thrown.getMessage().contains("randomisation"), thrown.getMessage());
        }

        @Test
        public void randomisationWithTooFewNumbersIsRejected() {
            // given
            final List<TypedEObject> rows = List.of(row(0.0, 10.0), row(1.0, 20.0));
            final TieNumbers numbers = new TieNumbers(0.5, new double[] {0.1});

            // when / then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> function(oneInput, oneOutput, rows, 1, TieBreaking.RANDOMISATION, numbers));
        }

        @Test
        public void numbersForAnotherRuleAreRejected() {
            // when / then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> function(oneInput, oneOutput, List.of(row(0.0, 10.0)), 1, TieBreaking.STONE,
                                                   new TieNumbers(0.5, new double[] {0.1})));
        }

        @Test
        public void numbersOutsideTheUnitIntervalAreRejected() {
            // when / then
            Assertions.assertThrows(IllegalArgumentException.class, () -> new TieNumbers(1.5, new double[] {0.1}));
            Assertions.assertThrows(IllegalArgumentException.class, () -> new TieNumbers(0.5, new double[] {-0.1}));
        }

        @Test
        public void noTrainingRowIsRejected() {
            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> function(oneInput, oneOutput, List.of(), 1, TieBreaking.STONE));

            // then
            Assertions.assertTrue(thrown.getMessage().contains("at least one training row"), thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given training matrices that do not fit")
    class MismatchedMatrices {
        @Test
        public void anotherNumberOfRowsOfTheOutputsIsRejected() {
            // given
            final double[][] inputs = {{0.0}, {1.0}};
            final double[][] outputs = {{10.0}};

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new KNNFunction(oneInput, oneOutput, inputs, outputs, 1, TieBreaking.STONE));

            // then
            Assertions.assertEquals("The kNN model has 2 training rows of inputs, but 1 of outputs.",
                                    thrown.getMessage());
        }

        @Test
        public void aRowWithAnotherNumberOfInputsIsRejected() {
            // given
            final double[][] inputs = {{0.0}, {1.0, 2.0}};
            final double[][] outputs = {{10.0}, {20.0}};

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new KNNFunction(oneInput, oneOutput, inputs, outputs, 1, TieBreaking.STONE));

            // then
            Assertions.assertEquals("A training row of the kNN model has 2 input values, but the model has the "
                                    + "inputs [x:0].", thrown.getMessage());
        }

        @Test
        public void aRowWithAnotherNumberOfOutputsIsRejected() {
            // given
            final double[][] inputs = {{0.0}, {1.0}};
            final double[][] outputs = {{10.0}, {20.0}};

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new KNNFunction(oneInput, twoOutputs, inputs, outputs, 1, TieBreaking.STONE));

            // then
            Assertions.assertEquals("A training row of the kNN model has 1 output values, but the model has the "
                                    + "outputs [y:0, y:1].", thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given a training value that is not a finite number")
    class NotFiniteTrainingValue {
        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void anInputIsRejectedWithTheFeatureAndTheValue(final double value) {
            // given
            final double[][] inputs = {{0.0}, {value}};
            final double[][] outputs = {{10.0}, {20.0}};

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new KNNFunction(oneInput, oneOutput, inputs, outputs, 1, TieBreaking.STONE));

            // then
            Assertions.assertEquals("The input 'x:0' of a training row of the kNN model is " + value + ", but the "
                                    + "model needs a finite number.", thrown.getMessage());
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void anOutputIsRejectedWithTheFeatureAndTheValue(final double value) {
            // given
            final double[][] inputs = {{0.0}, {1.0}};
            final double[][] outputs = {{10.0}, {value}};

            // when
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new KNNFunction(oneInput, oneOutput, inputs, outputs, 1, TieBreaking.STONE));

            // then
            Assertions.assertTrue(thrown.getMessage().startsWith("The output 'y:0' of a training row"),
                                  thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given the matrices a function was built from")
    class CopiedMatrices {
        private final double[][] inputs = {{0.0}, {1.0}};
        private final double[][] outputs = {{10.0}, {20.0}};
        private final KNNFunction function = new KNNFunction(oneInput, oneOutput, inputs, outputs, 1,
                                                             TieBreaking.STONE);

        @Test
        public void changingThemDoesNotChangeThePredictions() {
            // when
            inputs[0][0] = 5.0;
            outputs[0][0] = 99.0;

            // then
            Assertions.assertEquals(10.0, predict(function, 0.0).eGetAsDouble(y0));
        }

        @Test
        public void theFunctionGivesCopiesOfTheRows() {
            // given
            final double[][] givenInputs = function.getTrainingInputs();
            final double[][] givenOutputs = function.getTrainingOutputs();

            // when
            givenInputs[0][0] = 5.0;
            givenOutputs[0][0] = 99.0;

            // then
            Assertions.assertArrayEquals(new double[][] {{0.0}, {1.0}}, function.getTrainingInputs());
            Assertions.assertArrayEquals(new double[][] {{10.0}, {20.0}}, function.getTrainingOutputs());
            Assertions.assertEquals(10.0, predict(function, 0.0).eGetAsDouble(y0));
        }
    }
}
