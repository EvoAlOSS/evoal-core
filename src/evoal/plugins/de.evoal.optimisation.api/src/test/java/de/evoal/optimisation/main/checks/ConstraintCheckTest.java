package de.evoal.optimisation.main.checks;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
import org.junit.jupiter.api.function.Executable;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.ConstraintEvaluation;
import de.evoal.optimisation.api.constraints.ConstraintKind;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.FeatureValues;
import de.evoal.optimisation.api.constraints.LinearForm;
import de.evoal.optimisation.api.constraints.PartialViolationRecord;
import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.main.constraints.ExactMeasure;
import de.evoal.optimisation.main.constraints.ProjectionRepair;
import de.evoal.optimisation.main.constraints.SaturationRepair;

/**
 * The {@link ConstraintCheck}: its configuration checks, the test and the degrees it keeps.
 */
public class ConstraintCheckTest {
    private final ConstraintEvaluation evaluation = new ConstraintEvaluation();

    private final Space space = space();

    private final EStructuralFeature x = space.getEClass().getEStructuralFeature("x");

    private final EStructuralFeature y = space.getEClass().getEStructuralFeature("y");

    /**
     * 1 (box): {@code x >= 1}, 2 (sum): {@code x + y >= 2}, 3 (objective): reads an objective, 4 (box):
     *   {@code x <= 3}.
     */
    private final Constraints constraints = constraints(x, y);

    private Candidate candidate(final double valueOfX, final double valueOfY) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, valueOfX);
        input.eSet(y, valueOfY);

        return new Candidate(input, Lineage.NONE);
    }

    private static Constraints constraints(final EStructuralFeature x, final EStructuralFeature y) {
        final Map<EStructuralFeature, Double> lowerBoxCoefficients = Map.of(x, 1.0);
        final Map<EStructuralFeature, Double> sumCoefficients = new LinkedHashMap<>(Map.of(x, 1.0, y, 1.0));
        final Map<EStructuralFeature, Double> upperBoxCoefficients = Map.of(x, -1.0);
        final List<EStructuralFeature> objectives = List.of(y);

        final Constraint lowerBox = linear(1, "box", lowerBoxCoefficients, -1.0);
        final Constraint sum = linear(2, "sum", sumCoefficients, -2.0);
        final Constraint objective = new Constraint(3, "objective", "f >= 0", ConstraintKind.INEQUALITY, false,
                                                    List.of(), objectives, Map.of(), values -> values.valueOf(y), null);
        final Constraint upperBox = linear(4, "box", upperBoxCoefficients, 3.0);
        final List<Constraint> all = List.of(lowerBox, sum, objective, upperBox);

        return new Constraints(all);
    }

    private static Constraint linear(final int number,
                                     final String group,
                                     final Map<EStructuralFeature, Double> coefficients,
                                     final double constant) {
        final Set<EStructuralFeature> coefficientFeatures = coefficients.keySet();
        final List<EStructuralFeature> features = List.copyOf(coefficientFeatures);
        final LinearForm form = new LinearForm(coefficients, constant);

        return new Constraint(number, group, "c" + number, ConstraintKind.INEQUALITY, false, features, List.of(),
                              Map.of(), values -> linearValue(coefficients, constant, values), form);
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

    @BeforeEach
    public void measureExactly() {
        final ExactMeasure measure = new ExactMeasure(1.0e-4);
        evaluation.setUp(constraints, measure);
    }

    private static Space space() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

        for(final String name : List.of("x", "y")) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(feature);
        }

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given a check of the group 'box' that warns")
    class BoxCheck {
        private ConstraintCheck check;

        @Test
        public void aCandidateThatSatisfiesTheGroupPasses() {
            // given
            final Candidate candidate = candidate(2.0, 0.0);

            // when
            final Optional<String> failure = check.test(candidate);

            // then
            final Optional<String> expected = Optional.empty();
            Assertions.assertEquals(expected, failure);
        }

        @Test
        public void aViolatingCandidateFailsWithTheViolationOfTheGroup() {
            // given
            final Candidate belowLowerBound = candidate(0.5, 0.0);
            final Candidate aboveUpperBound = candidate(4.0, 0.0);

            // when
            final Optional<String> lowerFailure = check.test(belowLowerBound);
            final Optional<String> upperFailure = check.test(aboveUpperBound);

            // then
            final Optional<String> expectedLowerFailure =
                    Optional.of("violation 0.5 of the group 'box' (constraints 1)");
            final Optional<String> expectedUpperFailure =
                    Optional.of("violation 1.0 of the group 'box' (constraints 4)");
            Assertions.assertEquals(expectedLowerFailure, lowerFailure);
            Assertions.assertEquals(expectedUpperFailure, upperFailure);
        }

        @BeforeEach
        public void setUp() throws InitializationException {
            check = new ConstraintCheck("box", CheckReaction.WARN, 10, evaluation, null, CheckReaction.WARN);
        }

        @Test
        public void theDegreesAreKeptAndNotMeasuredAgainInTheEvaluation() {
            // given
            final Candidate candidate = candidate(0.5, 0.0);
            final TypedEObject objectives = space.newEObject();

            // when
            check.test(candidate);
            final long afterCheck = evaluation.numberOfEvaluations();
            final TypedEObject input = candidate.input();
            final PartialViolationRecord measured = candidate.measuredViolations();
            final ViolationRecord record = evaluation.measure(input, objectives, measured);

            // then the check measured 2 constraints, the evaluation the other 2
            final long afterEvaluation = evaluation.numberOfEvaluations();
            final Constraint lowerBox = constraints.get(1);
            final Constraint sum = constraints.get(2);
            final Constraint upperBox = constraints.get(4);
            final double lowerBoxDegree = record.degree(lowerBox);
            final double sumDegree = record.degree(sum);
            final double upperBoxDegree = record.degree(upperBox);

            Assertions.assertEquals(2, afterCheck);
            Assertions.assertEquals(4, afterEvaluation);
            Assertions.assertEquals(0.5, lowerBoxDegree);
            Assertions.assertEquals(1.5, sumDegree);
            Assertions.assertEquals(0.0, upperBoxDegree);
        }
    }

    @Nested
    @DisplayName("given a check of the group 'sum' that repairs with the projection repair")
    class SumCheckWithRepair {
        private ConstraintCheck check;

        @BeforeEach
        public void setUp() throws InitializationException {
            final ProjectionRepair repair = new ProjectionRepair();
            check = new ConstraintCheck("sum", CheckReaction.REPAIR, 10, evaluation, repair, CheckReaction.WARN);
        }

        @Test
        public void theRepairOfTheCheckRepairsTheGroup() {
            // given
            final Candidate candidate = candidate(0.0, 0.0);
            final TypedEObject input = candidate.input();

            // when
            final TypedEObject repaired = check.repair()
                                               .orElseThrow()
                                               .attempt()
                                               .apply(input);

            // then
            final String repairName = check.repair()
                                           .orElseThrow()
                                           .name();
            final Object repairedX = repaired.eGet(x);
            final Object repairedY = repaired.eGet(y);

            Assertions.assertEquals("projection-repair", repairName);
            Assertions.assertEquals(1.0, repairedX);
            Assertions.assertEquals(1.0, repairedY);
        }
    }

    @Nested
    @DisplayName("given a configuration that does not fit the constraints")
    class InvalidConfiguration {
        @Test
        public void aGroupWithConstraintsOnObjectivesIsRejected() {
            // when
            final Executable creation = () -> new ConstraintCheck("objective", CheckReaction.WARN, 10, evaluation, null,
                                                                  CheckReaction.WARN);

            // then
            Assertions.assertThrows(InitializationException.class, creation);
        }

        @Test
        public void anUndeclaredGroupIsRejected() {
            // when
            final Executable creation = () -> new ConstraintCheck("unknown", CheckReaction.WARN, 10, evaluation, null,
                                                                  CheckReaction.WARN);

            // then
            Assertions.assertThrows(InitializationException.class, creation);
        }

        @Test
        public void aRepairThatCannotHandleAConstraintOfTheGroupIsRejected() {
            // when
            final Executable repairOfTheSum = () -> new ConstraintCheck("sum", CheckReaction.REPAIR, 10, evaluation,
                                                                        new SaturationRepair(), CheckReaction.WARN);
            final Executable repairOfTheBox = () -> new ConstraintCheck("box", CheckReaction.REPAIR, 10, evaluation,
                                                                        new SaturationRepair(), CheckReaction.WARN);

            // then
            Assertions.assertThrows(InitializationException.class, repairOfTheSum);
            Assertions.assertDoesNotThrow(repairOfTheBox);
        }

        @Test
        public void theFallbackCannotBeRepair() {
            // when
            final Executable creation = () -> new ConstraintCheck("box", CheckReaction.REPAIR, 10, evaluation,
                                                                  new SaturationRepair(), CheckReaction.REPAIR);

            // then
            Assertions.assertThrows(InitializationException.class, creation);
        }

        @Test
        public void theReactionRepairAndTheRepairBelongTogether() {
            // when
            final Executable reactionWithoutRepair = () -> new ConstraintCheck("box", CheckReaction.REPAIR, 10,
                                                                               evaluation, null, CheckReaction.WARN);
            final Executable repairWithoutReaction = () -> new ConstraintCheck("box", CheckReaction.WARN, 10,
                                                                               evaluation, new SaturationRepair(),
                                                                               CheckReaction.WARN);

            // then
            Assertions.assertThrows(InitializationException.class, reactionWithoutRepair);
            Assertions.assertThrows(InitializationException.class, repairWithoutReaction);
        }
    }
}
