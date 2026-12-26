package de.evoal.optimisation.main.constraints;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.info.BoundaryExtractor;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.ConstraintKind;
import de.evoal.optimisation.api.constraints.FeatureValues;
import de.evoal.optimisation.api.constraints.LinearForm;

/**
 * The {@link SaturationRepair} and the {@link ProjectionRepair}.
 */
public class ConstraintRepairsTest {
    private final Space space = space();

    private final EStructuralFeature n = space.getEClass().getEStructuralFeature("n");

    private final EStructuralFeature x = space.getEClass().getEStructuralFeature("x");

    private final EStructuralFeature y = space.getEClass().getEStructuralFeature("y");

    /**
     * A real feature with the bounds (0, 1), both excluded, in the DDL.
     */
    private final EStructuralFeature z = space.getEClass().getEStructuralFeature("z");

    private TypedEObject candidate(final double valueOfX, final double valueOfY, final int valueOfN) {
        final TypedEObject candidate = space.newEObject();
        candidate.eSet(x, valueOfX);
        candidate.eSet(y, valueOfY);
        candidate.eSet(n, valueOfN);
        candidate.eSet(z, 0.5);

        return candidate;
    }

    /**
     * @return The constraint {@code sum of coefficient * feature + constant (kind) 0} with the
     *   given comparison, the features and coefficients alternate.
     */
    private static Constraint linear(final int number,
                                     final ConstraintKind kind,
                                     final boolean strict,
                                     final double constant,
                                     final Object... featuresAndCoefficients) {
        final Map<EStructuralFeature, Double> coefficients = terms(featuresAndCoefficients);
        final LinearForm form = new LinearForm(coefficients, constant);
        final Set<EStructuralFeature> coefficientFeatures = coefficients.keySet();
        final List<EStructuralFeature> features = List.copyOf(coefficientFeatures);

        return new Constraint(number, "g", "c" + number, kind, strict, features, List.of(), Map.of(),
                              values -> linearValue(coefficients, constant, values), form);
    }

    /**
     * @return The value of the linear function with the given coefficients and constant.
     */
    private static double linearValue(final Map<EStructuralFeature, Double> coefficients,
                                      final double constant,
                                      final FeatureValues values) {
        double sum = constant;
        for(final Map.Entry<EStructuralFeature, Double> term : coefficients.entrySet()) {
            final EStructuralFeature feature = term.getKey();
            sum += term.getValue() * values.valueOf(feature);
        }

        return sum;
    }

    private static Space space() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final Map<String, EDataType> features = new LinkedHashMap<>();
        features.put("x", EcorePackage.Literals.EDOUBLE);
        features.put("y", EcorePackage.Literals.EDOUBLE);
        features.put("n", EcorePackage.Literals.EINT);
        features.put("z", EcorePackage.Literals.EDOUBLE);

        features.forEach((name, type) -> {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(type);
            eClass.getEStructuralFeatures().add(feature);
        });

        final Optional<BoundaryExtractor.Bound> excludedZero = Optional.of(new BoundaryExtractor.Bound(0.0, false));
        final Optional<BoundaryExtractor.Bound> excludedOne = Optional.of(new BoundaryExtractor.Bound(1.0, false));
        final EAttribute z = (EAttribute) eClass.getEStructuralFeature("z");
        FeatureBoundaries.annotate(z, new BoundaryExtractor.Extracted(excludedZero, excludedOne));

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private static Map<EStructuralFeature, Double> terms(final Object... featuresAndCoefficients) {
        final Map<EStructuralFeature, Double> terms = new LinkedHashMap<>();
        for(int i = 0; i < featuresAndCoefficients.length; i += 2) {
            terms.put((EStructuralFeature) featuresAndCoefficients[i], (Double) featuresAndCoefficients[i + 1]);
        }

        return terms;
    }

    @Nested
    @DisplayName("given the saturation repair")
    class Saturation {
        private final SaturationRepair repair = new SaturationRepair();

        @Test
        public void anEqualitySetsTheFeatureToItsValue() {
            // given 4x - 1 = 0
            final Constraint equality = linear(1, ConstraintKind.EQUALITY, false, -1.0, x, 4.0);
            final List<Constraint> constraints = List.of(equality);
            final TypedEObject input = candidate(3.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            Assertions.assertEquals(0.25, repairedX);
        }

        @Test
        public void anIntegerFeatureTakesTheNearestIntegerOnTheFeasibleSide() {
            // given 2n - 3 >= 0, i.e. n >= 1.5
            final Constraint bound = linear(1, ConstraintKind.INEQUALITY, false, -3.0, n, 2.0);
            final List<Constraint> constraints = List.of(bound);
            final TypedEObject input = candidate(0.0, 0.0, -4);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedN = repaired.eGet(n);
            Assertions.assertEquals(2, repairedN);
        }

        @Test
        public void aSatisfiedBoundKeepsTheValue() {
            // given
            final Constraint bound = linear(1, ConstraintKind.INEQUALITY, false, -1.0, x, 1.0);
            final List<Constraint> constraints = List.of(bound);
            final TypedEObject input = candidate(2.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            Assertions.assertEquals(2.0, repairedX);
        }

        @Test
        public void aStrictBoundOfAnIntegerFeatureIsLeftByOneStep() {
            // given n - 3 > 0 and -n + 1 > 0
            final Constraint lower = linear(1, ConstraintKind.INEQUALITY, true, -3.0, n, 1.0);
            final Constraint upper = linear(2, ConstraintKind.INEQUALITY, true, 1.0, n, -1.0);
            final List<Constraint> lowerConstraints = List.of(lower);
            final List<Constraint> upperConstraints = List.of(upper);
            final TypedEObject belowLower = candidate(0.0, 0.0, 0);
            final TypedEObject aboveUpper = candidate(0.0, 0.0, 5);

            // when
            final TypedEObject repairedBelowLower = repair.repair(belowLower, lowerConstraints);
            final TypedEObject repairedAboveUpper = repair.repair(aboveUpper, upperConstraints);

            // then
            final Object repairedLowerN = repairedBelowLower.eGet(n);
            final Object repairedUpperN = repairedAboveUpper.eGet(n);
            Assertions.assertEquals(4, repairedLowerN);
            Assertions.assertEquals(0, repairedUpperN);
        }

        @Test
        public void aStrictBoundOfARealFeatureIsMeasuredLikeANonStrictOne() {
            // given
            final Constraint lower = linear(1, ConstraintKind.INEQUALITY, true, -3.0, x, 1.0);
            final List<Constraint> constraints = List.of(lower);
            final TypedEObject input = candidate(0.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            Assertions.assertEquals(3.0, repairedX);
        }

        @Test
        public void aViolatedLowerBoundSetsTheFeatureToTheBound() {
            // given 2x - 3 >= 0, i.e. x >= 1.5
            final Constraint bound = linear(1, ConstraintKind.INEQUALITY, false, -3.0, x, 2.0);
            final List<Constraint> constraints = List.of(bound);
            final TypedEObject input = candidate(0.5, 7.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            final Object repairedY = repaired.eGet(y);
            final Object inputX = input.eGet(x);
            Assertions.assertEquals(1.5, repairedX);
            Assertions.assertEquals(7.0, repairedY);
            Assertions.assertEquals(0.5, inputX, "the input is not changed");
        }

        @Test
        public void aViolatedUpperBoundSetsTheFeatureToTheBound() {
            // given -x + 1 >= 0, i.e. x <= 1
            final Constraint bound = linear(1, ConstraintKind.INEQUALITY, false, 1.0, x, -1.0);
            final List<Constraint> constraints = List.of(bound);
            final TypedEObject input = candidate(4.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            Assertions.assertEquals(1.0, repairedX);
        }

        @Test
        public void onlyLinearConstraintsOnOneFeatureCanBeRepaired() {
            // given
            final Constraint twoFeatures = linear(1, ConstraintKind.INEQUALITY, false, 0.0, x, 1.0, y, 1.0);
            final List<EStructuralFeature> nonLinearFeatures = List.of(x);
            final Constraint nonLinear = new Constraint(2, "g", "x * x >= 1", ConstraintKind.INEQUALITY, false,
                                                        nonLinearFeatures, List.of(), Map.of(),
                                                        values -> values.valueOf(x) * values.valueOf(x) - 1.0, null);
            final Constraint oneFeature = linear(3, ConstraintKind.INEQUALITY, false, 0.0, x, 1.0);

            // when
            final Optional<String> twoFeaturesReason = repair.cannotRepair(twoFeatures);
            final Optional<String> nonLinearReason = repair.cannotRepair(nonLinear);
            final Optional<String> oneFeatureReason = repair.cannotRepair(oneFeature);

            // then
            final boolean twoFeaturesRejected = twoFeaturesReason.isPresent();
            final boolean nonLinearRejected = nonLinearReason.isPresent();
            final boolean oneFeatureAccepted = oneFeatureReason.isEmpty();
            Assertions.assertTrue(twoFeaturesRejected);
            Assertions.assertTrue(nonLinearRejected);
            Assertions.assertTrue(oneFeatureAccepted);
        }
    }

    @Nested
    @DisplayName("given the projection repair")
    class Projection {
        private final ProjectionRepair repair = new ProjectionRepair();

        @Test
        public void anEqualityIsProjectedFromBothSides() {
            // given x - y = 0
            final Constraint equal = linear(1, ConstraintKind.EQUALITY, false, 0.0, x, 1.0, y, -1.0);
            final List<Constraint> constraints = List.of(equal);
            final TypedEObject input = candidate(3.0, 1.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            final Object repairedY = repaired.eGet(y);
            Assertions.assertEquals(2.0, repairedX);
            Assertions.assertEquals(2.0, repairedY);
        }

        @Test
        public void aProjectedValueIsNeverLeftOnTheInfeasibleSideByRoundingErrors() {
            // given 0.1x + 0.2y - 0.3 >= 0
            final Constraint inexact = linear(1, ConstraintKind.INEQUALITY, false, -0.3, x, 0.1, y, 0.2);
            final List<Constraint> constraints = List.of(inexact);
            final TypedEObject input = candidate(-1.7, 0.3, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final double repairedX = (double) repaired.eGet(x);
            final double repairedY = (double) repaired.eGet(y);
            final double g = 0.1 * repairedX + 0.2 * repairedY - 0.3;
            Assertions.assertTrue(g >= 0.0, "g = " + g);
            Assertions.assertTrue(g < 1.0e-12, "g = " + g);
        }

        @Test
        public void aViolatedInequalityMovesTheCandidateOntoItsHyperplane() {
            // given x + y - 2 >= 0 at (0, 0): t = 2 / 2 = 1
            final Constraint sum = linear(1, ConstraintKind.INEQUALITY, false, -2.0, x, 1.0, y, 1.0);
            final List<Constraint> constraints = List.of(sum);
            final TypedEObject input = candidate(0.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            final Object repairedY = repaired.eGet(y);
            Assertions.assertEquals(1.0, repairedX);
            Assertions.assertEquals(1.0, repairedY);
        }

        @Test
        public void aRealValueBeyondAnExcludedBoundMovesInsideIt() {
            // given z - 2 >= 0 and -z - 1 >= 0, projected to 2 and -1, outside of (0, 1)
            final Constraint aboveUpper = linear(1, ConstraintKind.INEQUALITY, false, -2.0, z, 1.0);
            final Constraint belowLower = linear(2, ConstraintKind.INEQUALITY, false, -1.0, z, -1.0);
            final List<Constraint> upperConstraints = List.of(aboveUpper);
            final List<Constraint> lowerConstraints = List.of(belowLower);
            final TypedEObject input = candidate(0.0, 0.0, 0);

            // when
            final TypedEObject repairedUpper = repair.repair(input, upperConstraints);
            final TypedEObject repairedLower = repair.repair(input, lowerConstraints);

            // then
            final Object upperZ = repairedUpper.eGet(z);
            final Object lowerZ = repairedLower.eGet(z);
            Assertions.assertEquals(Math.nextDown(1.0), upperZ);
            Assertions.assertEquals(Math.nextUp(0.0), lowerZ);
        }

        @Test
        public void integerFeaturesAreRounded() {
            // given n - 2.4 >= 0 -> projected to 2.4, rounded to 2 (a further attempt is needed)
            final Constraint lower = linear(1, ConstraintKind.INEQUALITY, false, -2.4, n, 1.0);
            final List<Constraint> constraints = List.of(lower);
            final TypedEObject input = candidate(0.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedN = repaired.eGet(n);
            Assertions.assertEquals(2, repairedN);
        }

        @Test
        public void onlyLinearConstraintsCanBeRepaired() {
            // given
            final List<EStructuralFeature> nonLinearFeatures = List.of(x, y);
            final Constraint nonLinear = new Constraint(1, "g", "x * y >= 1", ConstraintKind.INEQUALITY, false,
                                                        nonLinearFeatures, List.of(), Map.of(),
                                                        values -> values.valueOf(x) * values.valueOf(y) - 1.0, null);
            final Constraint constant = linear(2, ConstraintKind.INEQUALITY, false, 1.0);
            final Constraint twoFeatures = linear(3, ConstraintKind.INEQUALITY, false, 0.0, x, 1.0, y, 1.0);

            // when
            final Optional<String> nonLinearReason = repair.cannotRepair(nonLinear);
            final Optional<String> constantReason = repair.cannotRepair(constant);
            final Optional<String> twoFeaturesReason = repair.cannotRepair(twoFeatures);

            // then
            final boolean nonLinearRejected = nonLinearReason.isPresent();
            final boolean constantRejected = constantReason.isPresent();
            final boolean twoFeaturesAccepted = twoFeaturesReason.isEmpty();
            Assertions.assertTrue(nonLinearRejected);
            Assertions.assertTrue(constantRejected);
            Assertions.assertTrue(twoFeaturesAccepted);
        }

        @Test
        public void theConstraintsAreProjectedOnceInTheOrderOfTheDdl() {
            // given x >= 1, x + y <= 1, y <= -1 at (0, 0): the first gives (1, 0), the
            //   second holds there, the third gives (1, -1)
            final Constraint lower = linear(1, ConstraintKind.INEQUALITY, false, -1.0, x, 1.0);
            final Constraint sum = linear(2, ConstraintKind.INEQUALITY, false, 1.0, x, -1.0, y, -1.0);
            final Constraint upper = linear(3, ConstraintKind.INEQUALITY, false, -1.0, y, -1.0);
            final List<Constraint> constraints = List.of(lower, sum, upper);
            final TypedEObject input = candidate(0.0, 0.0, 0);

            // when
            final TypedEObject repaired = repair.repair(input, constraints);

            // then
            final Object repairedX = repaired.eGet(x);
            final Object repairedY = repaired.eGet(y);
            Assertions.assertEquals(1.0, repairedX);
            Assertions.assertEquals(-1.0, repairedY);
        }
    }
}
