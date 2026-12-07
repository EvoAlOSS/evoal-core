package de.evoal.optimisation.api.steps;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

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

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.SampleAggregation;
import de.evoal.optimisation.api.fitness.BatchEvaluation;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.fitness.FitnessPipeline;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.main.evaluation.ReEvaluation;

/**
 * The step that re-evaluates the population ({@link ReEvaluatePopulation}). The service returns the objective
 *   {@code y = n} for its n-th call (from 0).
 */
public class ReEvaluatePopulationTest {
    private static final Space SPACE = space();

    private static final EAttribute Y = objective();

    /**
     * The objective {@code y} of the space.
     */
    private static EAttribute objective() {
        final EClass eClass = SPACE.getEClass();
        final EStructuralFeature feature = eClass.getEStructuralFeature("y");

        return (EAttribute) feature;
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
    @DisplayName("given two members carried over from the previous iteration with the samples 0 and 1")
    class TwoCarriedOverMembers {
        private int calls;

        private final OptimisationValueComparator comparator = Mockito.mock(OptimisationValueComparator.class);

        private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

        private final Evaluator evaluator = new Evaluator(evaluationService,
                                                          new FitnessPipeline(new Goals(List.of()), List.of()),
                                                          comparator,
                                                          new ReEvaluation(1, SampleAggregation.MEAN));

        private OptionalLong remaining = OptionalLong.empty();

        private final SearchState state = new SearchState();

        @Test
        public void anExhaustedBudgetReEvaluatesTheCoveredMembersAndPassesTheExhaustionOn() {
            // given
            final List<Candidate> survivors = state.getPopulation();
            remaining = OptionalLong.of(1);
            final ReEvaluatePopulation step = new ReEvaluatePopulation(evaluator);

            // when
            final Executable execution = () -> step.execute(state);

            // then
            Assertions.assertThrows(EvaluationBudgetExhaustedException.class, execution);

            final List<Candidate> population = state.getPopulation();
            final Candidate first = population.get(0);
            final Candidate second = population.get(1);
            final int numberOfSamples = first.evaluation()
                                             .samples()
                                             .size();
            final Candidate secondSurvivor = survivors.get(1);
            final List<Candidate> expectedOutputs = List.of(first);
            final List<Candidate> outputs = step.outputs(state);

            Assertions.assertEquals(2, numberOfSamples);
            Assertions.assertSame(secondSurvivor, second);
            Assertions.assertEquals(expectedOutputs, outputs);
        }

        @Test
        public void everyMemberGetsOneMoreSampleAndIsMarkedAsReEvaluated() {
            // given
            final List<Candidate> survivors = state.getPopulation();
            final ReEvaluatePopulation step = new ReEvaluatePopulation(evaluator);

            // when
            step.execute(state);

            // then
            final List<Candidate> population = state.getPopulation();
            final int size = population.size();
            final Candidate first = population.get(0);
            final Candidate second = population.get(1);
            final List<Double> expectedSamples = List.of(0.0, 2.0);
            final List<Object> samples = first.evaluation()
                                              .samples()
                                              .samples()
                                              .stream()
                                              .map(output -> output.eGet(Y))
                                              .toList();
            final Object firstObjective = first.output()
                                               .eGet(Y);
            final Object secondObjective = second.output()
                                                 .eGet(Y);

            Assertions.assertEquals(2, size);
            Assertions.assertEquals(expectedSamples, samples);
            Assertions.assertEquals(1.0, firstObjective);
            Assertions.assertEquals(2.0, secondObjective);

            final Map<String, Object> expectedProperties = Map.of(ConfiguredEvaluationStrategy.RE_EVALUATED, true);
            for(int i = 0; i < 2; ++i) {
                final Candidate member = population.get(i);
                final Candidate survivor = survivors.get(i);
                final Lineage lineage = member.lineage();
                final Lineage.Kind kind = lineage.kind();
                final Candidate expectedPredecessor = survivor.lineage()
                                                              .predecessor();
                final Candidate predecessor = lineage.predecessor();
                final Map<String, Object> properties = lineage.properties();
                final int expectedAge = survivor.age();
                final int age = member.age();

                Assertions.assertEquals(Lineage.Kind.IDENTITY, kind);
                Assertions.assertSame(expectedPredecessor, predecessor);
                Assertions.assertEquals(expectedProperties, properties);
                Assertions.assertEquals(expectedAge, age);
            }

            final List<Candidate> outputs = step.outputs(state);
            Assertions.assertEquals(population, outputs);
        }

        /**
         * Evaluates a batch with the objective {@code y = n} for the n-th call, and fails when the batch is larger
         *   than the remaining evaluations.
         */
        private List<TypedEObject> numberedOutputs(final InvocationOnMock invocation) {
            final List<TypedEObject> batch = invocation.getArgument(0);
            if(remaining.isPresent() && batch.size() > remaining.getAsLong()) {
                throw new EvaluationBudgetExhaustedException(EvaluationSource.REAL, 0);
            }

            final List<TypedEObject> outputs = new ArrayList<>();
            for(int i = 0; i < batch.size(); ++i) {
                final TypedEObject output = SPACE.newEObject();
                output.eSet(Y, (double) calls++);
                outputs.add(output);
            }
            if(remaining.isPresent()) {
                final long left = remaining.getAsLong() - batch.size();
                remaining = OptionalLong.of(left);
            }

            return outputs;
        }

        @BeforeEach
        public void setUp() {
            Mockito.when(evaluationService.evaluateAll(Mockito.any())).thenAnswer(this::numberedOutputs);
            Mockito.when(evaluationService.remainingEvaluations()).thenAnswer(invocation -> remaining);
            Mockito.when(comparator.toValue(Mockito.any(), Mockito.any(), Mockito.any()))
                   .thenAnswer(invocation -> Mockito.mock(OptimisationValue.class));

            // two members carried over from the previous iteration, with the samples 0 and 1
            final TypedEObject a = Mockito.mock(TypedEObject.class, "a");
            final TypedEObject b = Mockito.mock(TypedEObject.class, "b");
            final List<TypedEObject> inputs = List.of(a, b);
            final BatchEvaluation batch = evaluator.evaluateAll(inputs);

            final List<Candidate> previous = new ArrayList<>();
            for(final Evaluation evaluation : batch.evaluations()) {
                final TypedEObject candidate = Mockito.mock(TypedEObject.class);
                final Candidate evaluated = Candidate.evaluated(candidate, evaluation, Lineage.NONE);
                previous.add(evaluated);
            }

            final List<Candidate> population = previous.stream()
                                                       .map(Candidate::survivor)
                                                       .toList();
            state.setPopulation(population);
        }
    }
}
