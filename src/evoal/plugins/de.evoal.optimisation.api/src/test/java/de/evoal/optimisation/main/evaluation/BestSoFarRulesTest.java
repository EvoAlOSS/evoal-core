package de.evoal.optimisation.main.evaluation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.evaluation.SampleAggregation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessBound;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.ObjectiveSamples;

/**
 * The rules that choose the best candidate so far ({@code 'best-so-far'}).
 */
public class BestSoFarRulesTest {
    private static final FitnessComponent COMPONENT = FitnessComponent.named("y");

    private static final FitnessLayout LAYOUT = new FitnessLayout(List.of(COMPONENT));

    private static final Space SPACE = space();

    private static final EAttribute Y = (EAttribute) SPACE.getEClass().getEStructuralFeature("y");

    private final OptimisationValue boundValue = Mockito.mock(OptimisationValue.class, "bound");

    private final OptimisationValue value = Mockito.mock(OptimisationValue.class, "value");

    /**
     * @return An evaluation with the given number of samples (y = 0, 1, ...), with a bound if
     *   requested.
     */
    private Evaluation evaluation(final int numberOfSamples, final boolean withBound) {
        final List<TypedEObject> outputs = new ArrayList<>();
        for(int i = 0; i < numberOfSamples; ++i) {
            final TypedEObject output = SPACE.newEObject();
            output.eSet(Y, (double) i);
            outputs.add(output);
        }

        final ObjectiveSamples samples = ObjectiveSamples.of(outputs, SampleAggregation.MEAN);
        final TypedEObject aggregate = samples.aggregate();
        final Fitness fitness = new Fitness(LAYOUT, new double[] {0.5});
        final Fitness boundedFitness = new Fitness(LAYOUT, new double[] {1.5});
        final FitnessBound bound = withBound ? new FitnessBound(boundedFitness, boundValue) : null;

        return new Evaluation(aggregate, fitness, value, ViolationRecord.NONE, samples, bound);
    }

    private static Space space() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Objectives");
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName("y");
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(attribute);
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given the rule 'best-record'")
    class Record {
        private final BestSoFarRule rule = BestRecord.INSTANCE;

        @Test
        public void everyCandidateCompetesByItsValue() {
            // given
            final Evaluation evaluation = evaluation(1, false);

            // when
            final Optional<OptimisationValue> rankingValue = rule.rankingValue(evaluation);

            // then
            final Optional<OptimisationValue> expected = Optional.of(value);
            Assertions.assertEquals(expected, rankingValue);
        }

        @Test
        public void theBestRecordIsKept() {
            // when
            final boolean followsEstimates = rule.followsEstimates();
            final OptionalDouble boundWeight = rule.boundWeight();

            // then
            final boolean withoutBoundWeight = boundWeight.isEmpty();
            Assertions.assertFalse(followsEstimates);
            Assertions.assertTrue(withoutBoundWeight);
        }
    }

    @Nested
    @DisplayName("given the rule 'best-current-estimate' with 3 minimum samples")
    class CurrentEstimate {
        private final BestSoFarRule rule = new BestCurrentEstimate(3);

        @Test
        public void aCandidateWithEnoughSamplesCompetesByItsValue() {
            // given
            final Evaluation evaluation = evaluation(3, false);

            // when
            final Optional<OptimisationValue> rankingValue = rule.rankingValue(evaluation);

            // then
            final Optional<OptimisationValue> expected = Optional.of(value);
            Assertions.assertEquals(expected, rankingValue);
        }

        @Test
        public void aCandidateWithTooFewSamplesDoesNotCompete() {
            // given
            final Evaluation evaluation = evaluation(2, false);

            // when
            final Optional<OptimisationValue> rankingValue = rule.rankingValue(evaluation);

            // then
            final Optional<OptimisationValue> expected = Optional.empty();
            Assertions.assertEquals(expected, rankingValue);
        }

        @Test
        public void theEstimatesAreFollowedWithoutABound() {
            // when
            final boolean followsEstimates = rule.followsEstimates();
            final OptionalDouble boundWeight = rule.boundWeight();

            // then
            final boolean withoutBoundWeight = boundWeight.isEmpty();
            Assertions.assertTrue(followsEstimates);
            Assertions.assertTrue(withoutBoundWeight);
        }
    }

    @Nested
    @DisplayName("given the rule 'best-confidence-bound' with weight 2 and 3 minimum samples")
    class ConfidenceBound {
        private final BestSoFarRule rule = new BestConfidenceBound(2.0, 3);

        @Test
        public void aCandidateWithEnoughSamplesCompetesByItsBound() {
            // given
            final Evaluation evaluation = evaluation(3, true);

            // when
            final Optional<OptimisationValue> rankingValue = rule.rankingValue(evaluation);

            // then
            final Optional<OptimisationValue> expected = Optional.of(boundValue);
            Assertions.assertEquals(expected, rankingValue);
        }

        @Test
        public void aCandidateWithoutBoundDoesNotCompete() {
            // given
            final Evaluation evaluation = evaluation(3, false);

            // when
            final Optional<OptimisationValue> rankingValue = rule.rankingValue(evaluation);

            // then
            final Optional<OptimisationValue> expected = Optional.empty();
            Assertions.assertEquals(expected, rankingValue);
        }

        @Test
        public void aCandidateWithTooFewSamplesDoesNotCompete() {
            // given
            final Evaluation evaluation = evaluation(2, true);

            // when
            final Optional<OptimisationValue> rankingValue = rule.rankingValue(evaluation);

            // then
            final Optional<OptimisationValue> expected = Optional.empty();
            Assertions.assertEquals(expected, rankingValue);
        }

        @Test
        public void theEvaluatorBoundsByTheWeight() {
            // when
            final boolean followsEstimates = rule.followsEstimates();
            final OptionalDouble boundWeight = rule.boundWeight();

            // then
            final double weight = boundWeight.getAsDouble();
            Assertions.assertTrue(followsEstimates);
            Assertions.assertEquals(2.0, weight);
        }
    }
}
