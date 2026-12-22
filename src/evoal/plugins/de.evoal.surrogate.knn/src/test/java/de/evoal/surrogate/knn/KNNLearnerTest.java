package de.evoal.surrogate.knn;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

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

/**
 * The training rows of {@link KNNLearner}: complete rows only, an error without any, and the
 *   warning about a constant model.
 */
public class KNNLearnerTest {
    private final EAttribute x = dataAttribute("x:0");
    private final EAttribute y = dataAttribute("y:0");
    private final Space space = space(x, y);
    private final Space inputs = space.subSpace(Stream.of(x));
    private final Space outputs = space.subSpace(Stream.of(y));

    /**
     * @return A real attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute dataAttribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    private KNNFunction learn(final int k, final List<TypedEObject> rows) {
        final KNNLearner learner = learner(k, rows);
        learner.learn();

        return (KNNFunction) learner.toFunction();
    }

    private KNNLearner learner(final int k, final List<TypedEObject> rows) {
        return learner(k, TieBreaking.STONE, RandomService.withSeed(42), rows);
    }

    private KNNLearner learner(final int k, final TieBreaking rule, final RandomService random,
                              final List<TypedEObject> rows) {
        final KNNLearner learner = new KNNLearner(k, rule, random);
        learner.setFeatureSpaces(inputs, outputs);
        rows.forEach(learner::add);

        return learner;
    }

    private double predict(final KNNFunction function, final double xValue) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, xValue);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output.eGetAsDouble(y);
    }

    private TypedEObject row(final double xValue, final double yValue) {
        final TypedEObject row = space.newEObject();
        row.eSet(x, xValue);
        row.eSet(y, yValue);

        return row;
    }

    /**
     * @return A row with y:0 only, e.g. a missing value of an ARFF file.
     */
    private TypedEObject rowWithoutInput(final double yValue) {
        final TypedEObject row = space.newEObject();
        row.eSet(y, yValue);

        return row;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given training rows with a value of exactly 0 (#355)")
    class ZeroValues {
        @Test
        public void aRowAtZeroIsLearned() {
            // when
            final KNNFunction function = learn(1, List.of(row(0.0, 5.0), row(1.0, 1.0), row(2.0, 1.0)));

            // then: the nearest neighbour of x = 0 is the row at 0, so the training error is 0
            Assertions.assertEquals(3, function.getNumberOfRows());
            Assertions.assertEquals(5.0, predict(function, 0.0));
            Assertions.assertEquals(1.0, predict(function, 1.0));
            Assertions.assertEquals(1.0, predict(function, 2.0));
        }
    }

    @Nested
    @DisplayName("given a training row without a value")
    class MissingValue {
        private final KNNFunction function = learn(1, List.of(row(0.0, 5.0), rowWithoutInput(3.0), row(2.0, 1.0)));

        @Test
        public void theRowIsLeftOut() {
            // when / then
            Assertions.assertEquals(2, function.getNumberOfRows());
        }

        @Test
        public void theWarningCountsTheCompleteRowsOnly() {
            // when / then
            Assertions.assertTrue(KNNLearner.constantModelWarning(2, function.getNumberOfRows()).isPresent());
        }
    }

    @Nested
    @DisplayName("given no complete training row")
    class NoCompleteRow {
        @Test
        public void learningFailsNamingTheOutputs() {
            // given
            final KNNLearner learner = learner(1, List.of(rowWithoutInput(3.0), rowWithoutInput(4.0)));

            // when
            final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class, learner::learn);

            // then
            Assertions.assertTrue(thrown.getMessage().contains("y:0"), thrown.getMessage());
        }

        @Test
        public void anEmptyTrainingDataFailsToo() {
            // when / then
            Assertions.assertThrows(IllegalStateException.class, learner(1, List.of())::learn);
        }
    }

    @Nested
    @DisplayName("given a learner that has not learnt")
    class NotLearnt {
        @Test
        public void thereIsNoFunction() {
            // when / then
            Assertions.assertThrows(IllegalStateException.class, learner(1, List.of(row(0.0, 1.0)))::toFunction);
        }
    }

    @Nested
    @DisplayName("given k and the number of complete training rows")
    class ConstantModelWarning {
        @Test
        public void aKBelowTheNumberOfRowsGivesNoWarning() {
            // when / then
            Assertions.assertTrue(KNNLearner.constantModelWarning(3, 5).isEmpty());
            Assertions.assertTrue(KNNLearner.constantModelWarning(4, 5).isEmpty());
        }

        @Test
        public void aKEqualToTheNumberOfRowsGivesAWarning() {
            // when
            final String warning = KNNLearner.constantModelWarning(5, 5).orElseThrow();

            // then
            Assertions.assertTrue(warning.contains("k = 5"), warning);
            Assertions.assertTrue(warning.contains("(5)"), warning);
            Assertions.assertTrue(warning.contains("constant"), warning);
        }

        @Test
        public void aKAboveTheNumberOfRowsGivesAWarning() {
            // when
            final String warning = KNNLearner.constantModelWarning(6, 5).orElseThrow();

            // then
            Assertions.assertTrue(warning.contains("k = 6"), warning);
            Assertions.assertTrue(warning.contains("(5)"), warning);
        }
    }

    @Nested
    @DisplayName("given the tie breaking by randomisation")
    class Randomisation {
        private final List<TypedEObject> rows = List.of(row(0.0, 10.0), row(-1.0, 20.0), row(1.0, 40.0),
                                                        rowWithoutInput(99.0));

        private KNNFunction learnWith(final RandomService random) {
            final KNNLearner learner = learner(2, TieBreaking.RANDOMISATION, random, rows);
            learner.learn();

            return (KNNFunction) learner.toFunction();
        }

        @Test
        public void theLearnerDrawsOneNumberPerCompleteRow() {
            // when
            final KNNFunction function = learnWith(RandomService.withSeed(42));

            // then
            Assertions.assertEquals(3, function.getTieNumbers().orElseThrow().rows().length);
        }

        @Test
        public void theNumbersComeFromTheStreamOfTheRule() {
            // given
            final RandomGenerator stream = RandomService.withSeed(42).random(KNNLearner.TIE_NUMBERS_STREAM);
            final TieNumbers expected = TieNumbers.draw(3, stream);

            // when
            final KNNFunction function = learnWith(RandomService.withSeed(42));

            // then
            Assertions.assertEquals(expected, function.getTieNumbers().orElseThrow());
        }

        @Test
        public void theSameSeedGivesTheSameModel() {
            // when
            final Optional<TieNumbers> first = learnWith(RandomService.withSeed(7)).getTieNumbers();
            final Optional<TieNumbers> second = learnWith(RandomService.withSeed(7)).getTieNumbers();

            // then
            Assertions.assertEquals(first, second);
        }

        @Test
        public void anotherSeedGivesOtherNumbers() {
            // when
            final Optional<TieNumbers> seven = learnWith(RandomService.withSeed(7)).getTieNumbers();
            final Optional<TieNumbers> eight = learnWith(RandomService.withSeed(8)).getTieNumbers();

            // then
            Assertions.assertNotEquals(seven, eight);
        }
    }

    @Nested
    @DisplayName("given a rule other than the randomisation")
    class OtherRule {
        @Test
        public void theModelHasNoNumbers() {
            // when / then
            Assertions.assertTrue(learn(1, List.of(row(0.0, 10.0))).getTieNumbers().isEmpty());
        }
    }
}
