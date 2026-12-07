package de.evoal.optimisation.api.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.main.fitness.AbsoluteDistance;
import de.evoal.optimisation.main.fitness.ObjectiveSelectionStep;
import de.evoal.optimisation.main.fitness.ScalingStep;
import de.evoal.optimisation.main.fitness.SquaredDistance;
import de.evoal.optimisation.main.fitness.TchebycheffStep;
import de.evoal.optimisation.main.fitness.WeightedSumStep;

/**
 * The fitness pipeline ({@link FitnessPipeline}): the direction step and the configured steps, their order, the
 *   layout and the rules for scalarisations and steps that require the units of the objectives.
 */
public class FitnessPipelineTest {
    private static Space space(final EDataType type, final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

        for(final String name : names) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(type);
            eClass.getEStructuralFeatures().add(feature);
        }

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * A step that adds one component, whose value is the number of components it got, and
     *   records what it saw.
     */
    private static final class AppendingStep implements FitnessStep {
        /**
         * The names of the steps in the order of their calls, shared by all steps of a test.
         */
        private final List<String> calls;

        /**
         * The contexts the step got.
         */
        private final List<FitnessContext> contexts = new ArrayList<>();

        /**
         * The fitness values the step got.
         */
        private final List<Fitness> inputs = new ArrayList<>();

        /**
         * The name of the step and of the component it adds.
         */
        private final String name;

        private AppendingStep(final String name, final List<String> calls) {
            this.name = name;
            this.calls = calls;
        }

        @Override
        public Fitness apply(final FitnessContext context, final Fitness current) {
            calls.add(name);
            contexts.add(context);
            inputs.add(current);

            final FitnessLayout currentLayout = current.layout();
            final FitnessLayout layout = layout(currentLayout);
            final int size = current.size();
            final double[] currentValues = current.values();
            final double[] values = new double[size + 1];
            System.arraycopy(currentValues, 0, values, 0, size);
            values[size] = size;

            return new Fitness(layout, values);
        }

        @Override
        public FitnessLayout layout(final FitnessLayout input) {
            final List<FitnessComponent> components = new ArrayList<>(input.components());
            final FitnessComponent component = FitnessComponent.named(name);
            components.add(component);

            return new FitnessLayout(components);
        }
    }

    @Nested
    @DisplayName("given a pipeline with configured steps")
    class ConfiguredSteps {
        private final List<String> calls = new ArrayList<>();

        private final AppendingStep first = new AppendingStep("first", calls);

        private final AppendingStep second = new AppendingStep("second", calls);

        private final Space space = space(EcorePackage.Literals.EDOUBLE, "a", "b");

        private final TypedEObject input = space.newEObject();

        private final EStructuralFeature b = space.getEClass().getEStructuralFeature("b");

        private final EStructuralFeature a = space.getEClass().getEStructuralFeature("a");

        private final Goals goals = new Goals(List.of(new Goal.Minimise(a), new Goal.Maximise(b)));

        private final FitnessPipeline pipeline = new FitnessPipeline(goals, List.of(first, second));

        @Test
        public void aStepThatReturnsOtherComponentsThanDeclaredIsRejected() {
            // given
            final FitnessStep inconsistent = (context, current) -> new Fitness(FitnessLayout.EMPTY, new double[0]);
            final List<FitnessStep> steps = List.of(inconsistent);
            final FitnessPipeline broken = new FitnessPipeline(goals, steps);
            final TypedEObject objectives = objectives(1.0, 2.0);

            // when
            final Executable application = () -> broken.apply(input, objectives);

            // then
            Assertions.assertThrows(IllegalStateException.class, application);
        }

        @Test
        public void eachStepGetsTheCandidateAndTheGoals() {
            // given
            final TypedEObject objectives = objectives(1.0, 2.0);

            // when
            pipeline.apply(input, objectives);

            // then
            final FitnessContext context = first.contexts.getFirst();
            final TypedEObject contextInput = context.input();
            final TypedEObject contextObjectives = context.objectives();
            final Goals contextGoals = context.goals();
            final FitnessContext contextOfSecond = second.contexts.getFirst();

            Assertions.assertSame(input, contextInput);
            Assertions.assertSame(objectives, contextObjectives);
            Assertions.assertSame(goals, contextGoals);
            Assertions.assertSame(context, contextOfSecond);
        }

        @Test
        public void eachStepGetsTheResultOfThePreviousStep() {
            // given
            final TypedEObject objectives = objectives(1.0, 2.0);

            // when
            final Fitness fitness = pipeline.apply(input, objectives);

            // then
            final double[] inputOfFirst = first.inputs.getFirst()
                                                      .values();
            final double[] inputOfSecond = second.inputs.getFirst()
                                                        .values();
            final double[] values = fitness.values();

            Assertions.assertArrayEquals(new double[] {1.0, -2.0}, inputOfFirst);
            Assertions.assertArrayEquals(new double[] {1.0, -2.0, 2.0}, inputOfSecond);
            Assertions.assertArrayEquals(new double[] {1.0, -2.0, 2.0, 3.0}, values);
        }

        private TypedEObject objectives(final double valueOfA, final double valueOfB) {
            final TypedEObject objectives = space.newEObject();
            objectives.eSet(a, valueOfA);
            objectives.eSet(b, valueOfB);

            return objectives;
        }

        @Test
        public void theComponentsOfTheGoalsReferToTheirGoals() {
            // when
            final FitnessLayout layout = pipeline.layout();

            // then
            final Goal goalOfA = goals.get(0);
            final Goal goalOfB = goals.get(1);
            final Goal goalOfTheFirstComponent = layout.component(0)
                                                       .goal()
                                                       .orElseThrow();
            final Goal goalOfTheSecondComponent = layout.component(1)
                                                        .goal()
                                                        .orElseThrow();
            final boolean theThirdComponentHasNoGoal = layout.component(2)
                                                             .goal()
                                                             .isEmpty();
            final int indexOfFirst = layout.indexOf("first");

            Assertions.assertEquals(goalOfA, goalOfTheFirstComponent);
            Assertions.assertEquals(goalOfB, goalOfTheSecondComponent);
            Assertions.assertTrue(theThirdComponentHasNoGoal);
            Assertions.assertEquals(2, indexOfFirst);
        }

        @Test
        public void theConfiguredStepsRunInTheirOrder() {
            // given
            final TypedEObject objectives = objectives(1.0, 2.0);

            // when
            pipeline.apply(input, objectives);

            // then
            final List<String> expected = List.of("first", "second");

            Assertions.assertEquals(expected, calls);
        }

        @Test
        public void theDirectionStepRunsFirst() {
            // when
            final List<FitnessStep> steps = pipeline.steps();

            // then
            final FitnessStep firstStep = steps.getFirst();
            final List<FitnessStep> expectedRest = List.of(first, second);
            final int numberOfSteps = steps.size();
            final List<FitnessStep> rest = steps.subList(1, numberOfSteps);

            Assertions.assertInstanceOf(DirectionStep.class, firstStep);
            Assertions.assertEquals(expectedRest, rest);
        }

        @Test
        public void theLayoutIsKnownBeforeTheFirstEvaluation() {
            // when
            final FitnessLayout layout = pipeline.layout();

            // then
            final List<String> expected = List.of("a", "b", "first", "second");
            final List<String> names = layout.components()
                                             .stream()
                                             .map(FitnessComponent::name)
                                             .toList();
            final boolean noStepCalled = calls.isEmpty();

            Assertions.assertEquals(expected, names);
            Assertions.assertTrue(noStepCalled);
        }
    }

    @Nested
    @DisplayName("given a pipeline with a scalarisation")
    class WithScalarisation {
        private final Space space = space(EcorePackage.Literals.EDOUBLE, "a", "b");

        private final EStructuralFeature b = space.getEClass().getEStructuralFeature("b");

        private final EStructuralFeature a = space.getEClass().getEStructuralFeature("a");

        private final Goals goals = new Goals(List.of(new Goal.Minimise(a), new Goal.Maximise(b)));

        /**
         * The weights 1 of both objectives.
         */
        private final Map<String, Double> unitWeights = Map.of("a", 1.0, "b", 1.0);

        @Test
        public void aScalarisationBeforeTheLastStepIsRejected() {
            // given
            final Map<String, Double> scales = Map.of("weighted-sum", 2.0);
            final List<FitnessStep> steps = List.of(new WeightedSumStep(unitWeights, true), new ScalingStep(scales));

            // when
            final Executable creation = () -> new FitnessPipeline(goals, steps);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aSecondScalarisationIsRejected() {
            // given
            final Map<String, Double> weightsOfTheSum = Map.of("weighted-sum", 1.0);
            final List<FitnessStep> steps = List.of(new WeightedSumStep(unitWeights, true),
                                                    new WeightedSumStep(weightsOfTheSum, false));

            // when
            final Executable creation = () -> new FitnessPipeline(goals, steps);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aTchebycheffScalarisationBeforeTheLastStepIsRejected() {
            // given
            final Map<String, Double> referencePoint = Map.of("a", 0.0, "b", 0.0);
            final Map<String, Double> scales = Map.of("tchebycheff", 2.0);
            final List<FitnessStep> steps = List.of(new TchebycheffStep(unitWeights, referencePoint),
                                                    new ScalingStep(scales));

            // when
            final Executable creation = () -> new FitnessPipeline(goals, steps);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        private Fitness fitnessOf(final List<FitnessStep> steps, final double valueOfA, final double valueOfB) {
            final FitnessPipeline pipeline = new FitnessPipeline(goals, steps);
            final TypedEObject input = space.newEObject();
            final TypedEObject objectives = space.newEObject();
            objectives.eSet(a, valueOfA);
            objectives.eSet(b, valueOfB);

            return pipeline.apply(input, objectives);
        }

        @Test
        public void scalingBeforeTheWeightedSumScalesTheComponent() {
            // given
            final Map<String, Double> scales = Map.of("b", 10.0);
            final List<FitnessStep> steps = List.of(new ScalingStep(scales),
                                                    new WeightedSumStep(unitWeights, false));

            // when
            final Fitness fitness = fitnessOf(steps, 1.0, 20.0);

            // then
            final double value = fitness.value(0);

            Assertions.assertEquals(1.0 - 2.0, value);
        }

        @Test
        public void theObjectiveSelectionKeepsTheCanonicalFitnessAndTheGoal() {
            // given
            final List<FitnessStep> steps = List.of(new ObjectiveSelectionStep("b"));

            // when
            final Fitness fitness = fitnessOf(steps, 1.0, 5.0);

            // then
            final double[] values = fitness.values();
            final Goal goalOfB = goals.get(1);
            final Goal goal = fitness.layout()
                                     .component(0)
                                     .goal()
                                     .orElseThrow();

            Assertions.assertArrayEquals(new double[] {-5.0}, values);
            Assertions.assertEquals(goalOfB, goal);
        }

        @Test
        public void theReferencePointOfTheTchebycheffScalarisationIsInTheCanonicalDirection() {
            // given: a is minimised, b is maximised, so the best b of 5 is the reference value -5
            final Map<String, Double> referencePoint = Map.of("a", 1.0, "b", -5.0);
            final List<FitnessStep> steps = List.of(new TchebycheffStep(unitWeights, referencePoint));

            // when
            final double atTheReferencePoint = fitnessOf(steps, 1.0, 5.0).value(0);
            final double worse = fitnessOf(steps, 2.0, 3.0).value(0);

            // then: max(2 - 1, -3 + 5)
            Assertions.assertEquals(0.0, atTheReferencePoint);
            Assertions.assertEquals(2.0, worse);
        }

        @Test
        public void theWeightedSumUsesTheCanonicalDirection() {
            // given: a is minimised, b is maximised, so the fitness is 0.5 * a + 0.5 * (-b)
            final List<FitnessStep> steps = List.of(new WeightedSumStep(unitWeights, true));

            // when
            final double better = fitnessOf(steps, 1.0, 5.0).value(0);
            final double worse = fitnessOf(steps, 2.0, 3.0).value(0);

            // then
            Assertions.assertEquals(-2.0, better);
            Assertions.assertEquals(-0.5, worse);
            Assertions.assertTrue(better < worse);
        }
    }

    /**
     * A step that requires the units of the objectives and keeps the fitness.
     */
    private static final class ObjectiveUnitsStep implements RequiresObjectiveUnits {
        @Override
        public Fitness apply(final FitnessContext context, final Fitness current) {
            return current;
        }
    }

    @Nested
    @DisplayName("given a step that requires the units of the objectives")
    class ObjectiveUnits {
        private final Space space = space(EcorePackage.Literals.EDOUBLE, "a");

        private final EStructuralFeature a = space.getEClass().getEStructuralFeature("a");

        private final Goals goals = new Goals(List.of(new Goal.Minimise(a)));

        @Test
        public void aCanonicalValueIsConvertedBackIntoTheObjective() {
            // given
            final Goal minimise = new Goal.Minimise(a);
            final Goal maximise = new Goal.Maximise(a);

            // when
            final double minimised = DirectionStep.toObjective(minimise, 2.5);
            final double maximised = DirectionStep.toObjective(maximise, -2.5);

            // then
            Assertions.assertEquals(2.5, minimised);
            Assertions.assertEquals(2.5, maximised);
        }

        @Test
        public void itIsRejectedAfterAScalarisation() {
            // given
            final Map<String, Double> weights = Map.of("a", 1.0);
            final List<FitnessStep> steps = List.of(new WeightedSumStep(weights, true), new ObjectiveUnitsStep());

            // when
            final Executable creation = () -> new FitnessPipeline(goals, steps);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void itIsRejectedAfterTheScaling() {
            // given
            final Map<String, Double> scales = Map.of("a", 2.0);
            final List<FitnessStep> steps = List.of(new ScalingStep(scales), new ObjectiveUnitsStep());

            // when
            final Executable creation = () -> new FitnessPipeline(goals, steps);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void itMayRunBeforeTheScaling() {
            // given
            final Map<String, Double> scales = Map.of("a", 2.0);
            final Map<String, Double> weights = Map.of("a", 1.0);
            final List<FitnessStep> steps = List.of(new ObjectiveUnitsStep(),
                                                    new ScalingStep(scales),
                                                    new WeightedSumStep(weights, true));

            // when
            final Executable creation = () -> new FitnessPipeline(goals, steps);

            // then
            Assertions.assertDoesNotThrow(creation);
        }

        @Test
        public void theCanonicalValueOfATargetCannotBeConvertedBack() {
            // given
            final Goal.Target target = new Goal.Target(a, 1.0, new AbsoluteDistance());

            // when
            final Executable conversion = () -> DirectionStep.toObjective(target, 0.5);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, conversion);
        }
    }

    @Nested
    @DisplayName("given a pipeline without configured steps")
    class DirectionOnly {
        private final Space space = space(EcorePackage.Literals.EDOUBLE, "y");

        private final EStructuralFeature y = space.getEClass().getEStructuralFeature("y");

        @Test
        public void aMaximisedObjectiveIsNegated() {
            // given
            final Goal goal = new Goal.Maximise(y);

            // when
            final double value = fitnessOf(goal, 2.5).value(0);

            // then
            Assertions.assertEquals(-2.5, value);
        }

        @Test
        public void aMaximisedZeroIsPositiveZero() {
            // given
            final Goal goal = new Goal.Maximise(y);

            // when
            final double value = fitnessOf(goal, 0.0).value(0);

            // then
            final int comparison = Double.compare(0.0, value);

            Assertions.assertEquals(0, comparison);
        }

        @Test
        public void aMinimisedObjectiveIsKept() {
            // given
            final Goal goal = new Goal.Minimise(y);

            // when
            final double value = fitnessOf(goal, 2.5).value(0);

            // then
            Assertions.assertEquals(2.5, value);
        }

        @Test
        public void aTargetBecomesTheDistanceOfTheGoal() {
            // given
            final Goal.Target absolute = new Goal.Target(y, 4.0, new AbsoluteDistance());
            final Goal.Target squared = new Goal.Target(y, 4.0, new SquaredDistance());

            // when
            final double absoluteBelow = fitnessOf(absolute, 2.5).value(0);
            final double absoluteAbove = fitnessOf(absolute, 5.5).value(0);
            final double absoluteAtTheTarget = fitnessOf(absolute, 4.0).value(0);
            final double squaredBelow = fitnessOf(squared, 2.5).value(0);
            final double squaredAtTheTarget = fitnessOf(squared, 4.0).value(0);

            // then
            Assertions.assertEquals(1.5, absoluteBelow);
            Assertions.assertEquals(1.5, absoluteAbove);
            Assertions.assertEquals(0.0, absoluteAtTheTarget);
            Assertions.assertEquals(2.25, squaredBelow);
            Assertions.assertEquals(0.0, squaredAtTheTarget);
        }

        private Fitness fitnessOf(final Goal goal, final double value) {
            final List<Goal> goals = List.of(goal);
            final List<FitnessStep> noSteps = List.of();
            final FitnessPipeline pipeline = new FitnessPipeline(new Goals(goals), noSteps);
            final TypedEObject input = space.newEObject();
            final TypedEObject objectives = space.newEObject();
            objectives.eSet(y, value);

            return pipeline.apply(input, objectives);
        }

        @Test
        public void onlyTheDirectionStepRuns() {
            // given
            final List<Goal> goals = List.of(new Goal.Minimise(y));
            final List<FitnessStep> noSteps = List.of();
            final FitnessPipeline pipeline = new FitnessPipeline(new Goals(goals), noSteps);

            // when
            final List<FitnessStep> steps = pipeline.steps();

            // then
            final int numberOfSteps = steps.size();
            final FitnessStep firstStep = steps.getFirst();

            Assertions.assertEquals(1, numberOfSteps);
            Assertions.assertInstanceOf(DirectionStep.class, firstStep);
        }
    }

    @Nested
    @DisplayName("given an integer objective")
    class IntegerObjective {
        private final Space space = space(EcorePackage.Literals.EINT, "n");

        private final EStructuralFeature n = space.getEClass().getEStructuralFeature("n");

        @Test
        public void theValueIsConvertedExactly() {
            // given
            final List<Goal> goals = List.of(new Goal.Minimise(n));
            final List<FitnessStep> noSteps = List.of();
            final FitnessPipeline pipeline = new FitnessPipeline(new Goals(goals), noSteps);
            final TypedEObject input = space.newEObject();
            final TypedEObject objectives = space.newEObject();
            objectives.eSet(n, Integer.MAX_VALUE);

            // when
            final Fitness fitness = pipeline.apply(input, objectives);

            // then
            final double value = fitness.value(0);

            Assertions.assertEquals((double) Integer.MAX_VALUE, value);
        }
    }
}
