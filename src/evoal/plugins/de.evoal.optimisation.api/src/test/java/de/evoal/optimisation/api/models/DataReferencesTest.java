package de.evoal.optimisation.api.models;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.MarkedTypes;
import de.evoal.optimisation.ReferenceTypes;
import de.evoal.optimisation.ReferenceTypes.Route;
import de.evoal.optimisation.api.builder.ValueDrawer;

/**
 * The data that models refer to ({@code @OneOf}) and the boundaries that their numbers take from it
 *   ({@code @WithinBoundariesOf}), for DL types and for the classes of an Ecore metamodel.
 */
public class DataReferencesTest {
    private static final int DRAWS = 500;

    private static final String ONE_OF = "https://evoal.de/v202704/models/optimisation/one-of";

    private static final String WITHIN = "https://evoal.de/v202704/models/optimisation/within-boundaries-of";

    private static final String PROBLEM_DATA = "de.evoal.optimisation.test.references.references.signal-problem.";

    private static void assertBoundaries(final double lower, final double upper, final Boundaries boundaries) {
        Assertions.assertEquals(lower, boundaries.lower().doubleValue());
        Assertions.assertTrue(boundaries.lowerIncluded());
        Assertions.assertEquals(upper, boundaries.upper().doubleValue());
        Assertions.assertTrue(boundaries.upperIncluded());
    }

    @Nested
    @DisplayName("given a speed from 0 to 30 and a load from 100 to 200")
    class TwoSignals {
        private final EAttribute load = ReferenceTypes.realData("load", 100.0, 200.0);

        private final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);

        private final EAttribute time = ReferenceTypes.realData("time", 0.0, 50.0);

        @ParameterizedTest
        @EnumSource
        public void aReferenceGetsOnlyTheListedData(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = values(types);
            final EObject comparison = types.create("Comparison");
            final EStructuralFeature signal = types.featureOf("Comparison", "signal");
            final RandomGenerator random = ReferenceTypes.random(1);

            // when
            final Set<Object> drawn = new HashSet<>();
            for(int i = 0; i < DRAWS; i++) {
                drawn.add(values.draw(comparison, signal, random));
            }

            // then
            Assertions.assertEquals(Set.of(speed, load), drawn);
            Assertions.assertEquals(List.of(speed, load), values.dataOf(signal));
            Assertions.assertEquals(Optional.empty(), values.problemOf(signal));
        }

        @ParameterizedTest
        @EnumSource
        public void aThresholdKeepsTheBoundariesOfTheSignalOfItsObject(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = values(types);
            final EAttribute threshold = types.attributeOf("Comparison", "threshold");
            final EObject ofSpeed = types.create("Comparison", "signal", speed);
            final EObject ofLoad = types.create("Comparison", "signal", load);
            final RandomGenerator random = ReferenceTypes.random(2);

            // then
            assertBoundaries(0.0, 30.0, values.boundariesOf(ofSpeed, threshold));
            assertBoundaries(100.0, 200.0, values.boundariesOf(ofLoad, threshold));
            for(int i = 0; i < DRAWS; i++) {
                final double drawnSpeed = (Double) values.draw(ofSpeed, threshold, random);
                final double drawnLoad = (Double) values.drawOther(ofLoad, threshold, 150.0, random);
                Assertions.assertTrue(0.0 <= drawnSpeed && drawnSpeed <= 30.0, "speed " + drawnSpeed);
                Assertions.assertTrue(100.0 <= drawnLoad && drawnLoad <= 200.0, "load " + drawnLoad);
            }
        }

        @ParameterizedTest
        @EnumSource
        public void anInheritedThresholdKeepsThem(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = values(types);
            final EAttribute threshold = types.attributeOf("Weighted", "threshold");
            final EStructuralFeature signal = types.featureOf("Weighted", "signal");
            final EObject weighted = types.create("Weighted", "signal", load);

            // then
            assertBoundaries(100.0, 200.0, values.boundariesOf(weighted, threshold));
            final EClass type = weighted.eClass();
            final EAttribute weight = types.attributeOf("Weighted", "weight");
            Assertions.assertEquals(List.of(threshold), values.dependentsOf(type, signal));
            Assertions.assertTrue(values.isReference(signal));
            Assertions.assertTrue(values.isDependent(threshold));
            Assertions.assertFalse(values.isDependent(weight));
        }

        @ParameterizedTest
        @EnumSource
        public void aStartKeepsTheBoundariesOfTheTimeAndItsOwn(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = values(types);
            final EAttribute start = types.attributeOf("Window", "start");
            final EObject window = types.create("Window");

            // then: the own boundary 10 is exclusive and the tighter one
            final Boundaries boundaries = values.boundariesOf(window, start);
            final double lower = Math.nextUp(10.0);
            assertBoundaries(lower, 50.0, boundaries);
        }

        private ValueDrawer values(final ReferenceTypes types) {
            final Problem problem = types.problem(List.of(speed, load), time);

            return types.values(problem);
        }
    }

    @Nested
    @DisplayName("given a time with boundaries of its own")
    class CombinedBoundaries {
        @ParameterizedTest
        @EnumSource
        public void theTighterSideAppliesAndAtEqualValuesTheExclusiveOne(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);

            // then
            final double lower = Math.nextUp(10.0);
            final double upper = Math.nextDown(50.0);
            assertBoundaries(20.0, upper, boundariesOfStart(types, 20.0, 50.0, false));
            assertBoundaries(lower, 50.0, boundariesOfStart(types, 10.0, 50.0, true));
            assertBoundaries(lower, 50.0, boundariesOfStart(types, -50.0, 50.0, true));
        }

        private static Boundaries boundariesOfStart(final ReferenceTypes types, final double lower,
                                                    final double upper, final boolean upperInclusive) {
            final EAttribute time = ReferenceTypes.realData("time", lower, true, upper, upperInclusive);
            final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);
            final Problem problem = types.problem(List.of(speed), time);
            final ValueDrawer values = types.values(problem);
            final EAttribute start = types.attributeOf("Window", "start");
            final EObject window = types.create("Window");

            return values.boundariesOf(window, start);
        }

        @ParameterizedTest
        @EnumSource
        public void boundariesThatLeaveNoValueAreAnError(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> boundariesOfStart(types, 0.0, 10.0, true));

            // then
            Assertions.assertEquals("'Window.start' needs '" + PROBLEM_DATA + "time', but the boundaries of the data "
                                    + "'time' and of the attribute leave no value.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an integer attribute")
    class Integers {
        @ParameterizedTest
        @EnumSource
        public void theBoundariesAreRoundedInwards(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);

            // then
            final EAttribute exclusiveUpper = ReferenceTypes.realData("x", 0.5, true, 3.0, false);
            final EAttribute fractions = ReferenceTypes.realData("x", -2.7, 3.9);
            final EAttribute exclusiveLower = ReferenceTypes.realData("x", 0.0, false, 3.0, true);
            final EAttribute integers = ReferenceTypes.integerData("x", -4, 7);
            assertBoundaries(1, 2, boundariesOfLevel(types, exclusiveUpper));
            assertBoundaries(-2, 3, boundariesOfLevel(types, fractions));
            assertBoundaries(1, 3, boundariesOfLevel(types, exclusiveLower));
            assertBoundaries(-4, 7, boundariesOfLevel(types, integers));
        }

        @ParameterizedTest
        @EnumSource
        public void veryLargeBoundariesAreCutToTheRangeOfInt(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute data = ReferenceTypes.realData("x", -1.0e300, 1.0e300);
            final Problem problem = types.problem(List.of(data), null);
            final ValueDrawer values = types.values(problem);
            final EAttribute level = types.attributeOf("Levels", "level");
            final EObject object = types.create("Levels", "signal", data);
            final RandomGenerator random = ReferenceTypes.random(3);

            // then
            assertBoundaries(Integer.MIN_VALUE, Integer.MAX_VALUE, values.boundariesOf(object, level));
            for(int i = 0; i < DRAWS; i++) {
                Assertions.assertInstanceOf(Integer.class, values.draw(object, level, random));
            }
        }

        @ParameterizedTest
        @EnumSource
        public void everyNumberWithinTheBoundariesIsDrawn(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute data = ReferenceTypes.realData("x", 0.5, true, 4.0, false);
            final Problem problem = types.problem(List.of(data), null);
            final ValueDrawer values = types.values(problem);
            final EAttribute level = types.attributeOf("Levels", "level");
            final EObject object = types.create("Levels", "signal", data);
            final RandomGenerator random = ReferenceTypes.random(4);

            // when
            final Set<Object> drawn = new HashSet<>();
            final Set<Object> others = new HashSet<>();
            for(int i = 0; i < DRAWS; i++) {
                drawn.add(values.draw(object, level, random));
                others.add(values.drawOther(object, level, 2, random));
            }

            // then
            Assertions.assertEquals(Set.of(1, 2, 3), drawn);
            Assertions.assertEquals(Set.of(1, 3), others);
        }

        private static Boundaries boundariesOfLevel(final ReferenceTypes types, final EAttribute data) {
            final Problem problem = types.problem(List.of(data), null);
            final ValueDrawer values = types.values(problem);
            final EAttribute level = types.attributeOf("Levels", "level");
            final EObject object = types.create("Levels", "signal", data);

            return values.boundariesOf(object, level);
        }
    }

    @Nested
    @DisplayName("given a unique array of at least 3 integers whose boundaries follow its signal")
    class UniqueArrayWithinTheSignal {
        private final ReferenceTypes types = new ReferenceTypes(Route.ECORE);

        private final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);

        private List<String> problemsOf(final String type, final EAttribute... signals) {
            final Problem problem = types.problem(List.of(signals), null);
            final ValueDrawer values = types.values(problem);

            return types.tables(values, type)
                        .problems();
        }

        @Test
        public void aSignalWithTooFewValuesStopsTheSearchAndIsNamed() {
            // given
            final EAttribute tiny = ReferenceTypes.integerData("tiny", 0, 1);

            // when
            final List<String> problems = problemsOf("UniqueLevels", speed, tiny);

            // then
            final String expected = "'UniqueLevels.levels' is a unique array that needs at least 3 different values, "
                                    + "but its type has only 2 within its boundaries and those of the data 'tiny'";
            Assertions.assertEquals(List.of(expected), problems);
        }

        @Test
        public void signalsWithEnoughValuesAreNoProblem() {
            // given
            final EAttribute load = ReferenceTypes.integerData("load", 100, 102);

            // when
            final List<String> problems = problemsOf("UniqueLevels", speed, load);

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void narrowOwnBoundariesCountWithinEveryWideSignal() {
            // when: the drawer takes the tighter side of the attribute and the data
            final List<String> problems = problemsOf("NarrowUniqueLevels", speed);

            // then
            final String expected = "'NarrowUniqueLevels.levels' is a unique array that needs at least 3 different "
                                    + "values, but its type has only 2 within its boundaries and those of the data "
                                    + "'speed'";
            Assertions.assertEquals(List.of(expected), problems);
        }
    }

    @Nested
    @DisplayName("given real data that spans the whole range of double")
    class LargeRealData {
        @ParameterizedTest
        @EnumSource
        public void theDrawnNumbersAreFinite(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute data = ReferenceTypes.realData("x", -Double.MAX_VALUE, Double.MAX_VALUE);
            final Problem problem = types.problem(List.of(data), null);
            final ValueDrawer values = types.values(problem);
            final EAttribute threshold = types.attributeOf("Comparison", "threshold");
            final EObject comparison = types.create("Comparison", "signal", data);
            final RandomGenerator random = ReferenceTypes.random(5);

            // then
            for(int i = 0; i < DRAWS; i++) {
                final double drawn = (Double) values.draw(comparison, threshold, random);
                Assertions.assertTrue(Double.isFinite(drawn), "threshold " + drawn);
            }
        }
    }

    @Nested
    @DisplayName("given a single signal")
    class SingleSignal {
        @ParameterizedTest
        @EnumSource
        public void itIsDrawnWithoutARandomNumber(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);
            final Problem problem = types.problem(List.of(speed), null);
            final ValueDrawer values = types.values(problem);
            final EStructuralFeature signal = types.featureOf("Comparison", "signal");
            final EObject comparison = types.create("Comparison");
            final RandomGenerator random = ReferenceTypes.random(6);
            final RandomGenerator untouched = ReferenceTypes.random(6);

            // when
            final Object drawn = values.draw(comparison, signal, random);
            final Object other = values.drawOther(comparison, signal, speed, random);

            // then
            Assertions.assertSame(speed, drawn);
            Assertions.assertSame(speed, other);
            final long expectedNext = untouched.nextLong();
            final long next = random.nextLong();
            Assertions.assertEquals(expectedNext, next);
        }
    }

    @Nested
    @DisplayName("given an attribute of the type data without @OneOf")
    class UnmarkedData {
        @ParameterizedTest
        @EnumSource
        public void itCannotBeDrawn(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);
            final Problem problem = types.problem(List.of(speed), null);
            final ValueDrawer values = types.values(problem);

            // when
            final List<String> problems = types.tables(values, "Unmarked")
                                               .problems();

            // then
            Assertions.assertEquals(List.of("'Unmarked.signal' has the type data without @OneOf, which names the data "
                                            + "that it can refer to"), problems);
        }
    }

    @Nested
    @DisplayName("given a class of an Ecore metamodel that breaks a rule")
    class RulesOfMetamodels {
        private final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);

        private final ReferenceTypes types = new ReferenceTypes(Route.ECORE);

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                "ListOfSignals | signals | has the type data of an array",
                "MarkedNumber | signal | has the annotation ONE_OF, which is only allowed on a reference of the type "
                        + "ecore::EStructuralFeature without containment",
                "SingleAsList | signal | refers to data of 'DATA.time', but this is no array of data",
                "OwnList | signal | refers to data of 'self.other', but this is no attribute of the data of the "
                        + "problem",
                "UnknownList | signal | refers to data of 'DATA.unknown', but the data of the problem 'regression' has "
                        + "the type 'de.evoal.optimisation.test.references.references.signal-problem' without this "
                        + "attribute",
                "MarkedText | label | has the annotation WITHIN, which is only allowed on an attribute of the type "
                        + "int or double",
                "ListAsBoundaries | threshold | takes its boundaries from 'DATA.signals', but this is an array, so it "
                        + "names no single data",
                "UnknownOwn | threshold | takes its boundaries from 'self.signal', but this is no reference of the "
                        + "same class to data of the problem",
                "ContainedWithin | window | has the annotation WITHIN, which is only allowed on an attribute of the "
                        + "type int or double",
                "ContainedListWithin | windows | has the annotation WITHIN, which is only allowed on an attribute of "
                        + "the type int or double",
                "UnboundedWithin | windows | has the annotation WITHIN, which is only allowed on an attribute of the "
                        + "type int or double",
                "OtherWithin | window | has the annotation WITHIN, which is only allowed on an attribute of the type "
                        + "int or double",
                "ContainedOneOf | window | has the annotation ONE_OF, which is only allowed on a reference of the "
                        + "type ecore::EStructuralFeature without containment",
                "ContainedListOneOf | windows | has the annotation ONE_OF, which is only allowed on a reference of "
                        + "the type ecore::EStructuralFeature without containment",
                "UnboundedOneOf | windows | has the annotation ONE_OF, which is only allowed on a reference of the "
                        + "type ecore::EStructuralFeature without containment",
                "OtherOneOf | window | has the annotation ONE_OF, which is only allowed on a reference of the type "
                        + "ecore::EStructuralFeature without containment",
                "OtherListOneOf | windows | has the annotation ONE_OF, which is only allowed on a reference of the "
                        + "type ecore::EStructuralFeature without containment",
                "OptionalOwn | threshold | takes its boundaries from 'self.signal', but this is optional, and without "
                        + "data there are no boundaries"})
        public void theTablesOfTheModelsNameIt(final String type, final String feature, final String reason) {
            // given
            final EAttribute time = ReferenceTypes.realData("time", 0.0, 50.0);
            final Problem problem = types.problem(List.of(speed), time);
            final ValueDrawer values = types.values(problem);
            final String arrayOfData = "is an array of data, and only a single attribute can refer to data of the "
                                       + "problem with @OneOf";
            final String expected = reason.replace("has the type data of an array", arrayOfData)
                                          .replace("ONE_OF", ONE_OF)
                                          .replace("WITHIN", WITHIN)
                                          .replace("DATA.", PROBLEM_DATA);

            // when
            final List<String> problems = types.tables(values, type)
                                               .problems();

            // then
            Assertions.assertEquals(List.of("'" + type + "." + feature + "' " + expected), problems);
        }

        @Test
        public void anAnnotationWithoutItsDetailIsAnError() {
            // given
            final Problem problem = types.problem(List.of(speed), null);
            final ValueDrawer values = types.values(problem);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> types.tables(values, "WithoutValues"));

            // then
            Assertions.assertEquals("'WithoutValues.signal' has the annotation " + ONE_OF + " without 'values'.",
                                    e.getMessage());
        }

        @Test
        public void dataThatDoesNotFitIsNamed() {
            // given
            final EAttribute unbounded = ReferenceTypes.unboundedData("free");
            final EAttribute sameName = ReferenceTypes.realData("speed", 0.0, 1.0);

            // then
            final String threshold = "'Comparison.threshold' takes its boundaries from 'self.signal', but ";
            final String signal = "'Comparison.signal' refers to data of '" + PROBLEM_DATA + "signals', but ";
            final Problem withUnbounded = types.problem(List.of(speed, unbounded), null);
            final Problem withSameName = types.problem(List.of(speed, sameName), null);
            final Problem withoutSignals = types.problem(List.of(), null);
            final Problem withoutData = MarkedTypes.problem(null);
            assertProblems(withUnbounded,
                           threshold + "the data 'free' needs a lower and an upper boundary");
            assertProblems(withSameName, signal + "it names several data with the name 'speed'");
            assertProblems(withoutSignals, signal + "it names no data in the problem 'regression'");
            assertProblems(withoutData, signal + "the problem 'regression' gives no data ('given')");
            assertProblems(null, signal + "the run has no problem");
        }

        /**
         * Checks that the comparison has the problem, and the subtype that inherits its attributes has it too.
         */
        private void assertProblems(final Problem problem, final String expected) {
            final String inherited = expected.replace("'Comparison.", "'Weighted.");
            final ValueDrawer values = types.values(problem);
            final List<String> problems = types.tables(values, "Comparison")
                                               .problems();

            Assertions.assertEquals(List.of(expected, inherited), problems);
        }
    }
}
