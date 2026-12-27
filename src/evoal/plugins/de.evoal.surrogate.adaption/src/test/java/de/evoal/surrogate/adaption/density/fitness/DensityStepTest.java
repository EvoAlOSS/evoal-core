package de.evoal.surrogate.adaption.density.fitness;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import smile.stat.distribution.GaussianDistribution;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.fitness.DirectionStep;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.TargetDistance;
import de.evoal.optimisation.main.fitness.AbsoluteDistance;
import de.evoal.optimisation.main.fitness.RelativeDistance;
import de.evoal.optimisation.main.fitness.SquaredDistance;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.io.pson.Parameter;

import de.evoal.surrogate.adaption.density.model.GaussianDensityData;
import de.evoal.surrogate.adaption.density.model.KernelDensityData;

/**
 * The density adaption: the formula (kept until #288 is decided), the probability in the form of Plump et al. (2022)
 *   with the range of the training values, the source-based probability over the inputs in the order of the model, the
 *   target-based probability at the prediction and the goals it adapts.
 */
public class DensityStepTest {
    private final EAttribute x0 = attribute("x:0");
    private final EAttribute x1 = attribute("x:1");
    private final EAttribute y = attribute("y:0");
    private final Space space = space(x0, x1, y);

    private static EAttribute attribute(final String name) {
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

    private static double normalPdf(final double x, final double mu, final double sigma) {
        return Math.exp(-0.5 * Math.pow((x - mu) / sigma, 2)) / (sigma * Math.sqrt(2.0 * Math.PI));
    }

    /**
     * @return The context of a candidate whose prediction of {@code y:0} is the given value.
     */
    private FitnessContext contextWithPrediction(final double prediction) {
        final TypedEObject candidate = space.newEObject();
        final TypedEObject objectives = space.newEObject();
        objectives.eSet(y, prediction);

        return new FitnessContext(candidate, objectives, null);
    }

    /**
     * @return The target-based probability with the density of the output {@code y:0}.
     */
    private static DensityStep.Probability targetBased(final DensityStep.FeatureDensity density) {
        final Map<String, DensityStep.FeatureDensity> targets = Map.of("y:0", density);

        return new DensityStep.Probability(DensityStep.Kind.TARGET_BASED, List.of(), targets);
    }

    @Nested
    @DisplayName("given a probability")
    class Formula {
        @Test
        public void aProbabilityOfOneKeepsThePrediction() {
            // when / then
            Assertions.assertEquals(4.0, DensityStep.adapt(4.0, 1.0, 1.0, 1.0));
        }

        @Test
        public void theFormulaWeightsThePredictionAndAddsThePenalty() {
            // when
            final double adapted = DensityStep.adapt(4.0, 0.5, 2.0, 1.0);

            // then: 4 * 0.5^2 + (1 - 0.5) / 0.5^1
            Assertions.assertEquals(1.0 + 1.0, adapted, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a candidate far from the training data")
    class FarFromTheData {
        private final KernelDensityData data = new KernelDensityData(0.05, new double[] {0.0, 0.5, 1.0});

        @Test
        public void aZeroProbabilityGivesPositiveInfinityNotNaN() {
            // given: the density underflows to 0 far from the training values
            final DensityStep.FeatureDensity density = new DensityStep.FeatureDensity(x0, data);
            final double probability = density.probability(100.0);

            // when
            final double adaptedPositive = DensityStep.adapt(4.0, probability, 1.0, 2.0);
            final double adaptedNegative = DensityStep.adapt(-4.0, probability, 1.0, 2.0);
            final double adaptedZero = DensityStep.adapt(0.0, probability, 1.0, 2.0);

            // then
            Assertions.assertEquals(0.0, probability);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, adaptedPositive);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, adaptedNegative);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, adaptedZero);
        }
    }

    @Nested
    @DisplayName("given an infinite value of the previous step of a chain")
    class InfiniteValue {
        @Test
        public void theValueStaysInfiniteAlsoWhereTheProbabilityIsZero() {
            // when: +∞ · 0^r would be NaN
            final double positiveAtZero = DensityStep.adapt(Double.POSITIVE_INFINITY, 0.0, 1.0, 2.0);
            final double negativeAtZero = DensityStep.adapt(Double.NEGATIVE_INFINITY, 0.0, 1.0, 2.0);
            final double positiveAtHalf = DensityStep.adapt(Double.POSITIVE_INFINITY, 0.5, 1.0, 2.0);

            // then
            Assertions.assertEquals(Double.POSITIVE_INFINITY, positiveAtZero);
            Assertions.assertEquals(Double.NEGATIVE_INFINITY, negativeAtZero);
            Assertions.assertEquals(Double.POSITIVE_INFINITY, positiveAtHalf);
        }
    }

    @Nested
    @DisplayName("given a kernel density with h = 0.25 of the training values 0, 0.5 and 1")
    class PaperFormOnUnitRange {
        private final KernelDensityData data = new KernelDensityData(0.25, new double[] {0.0, 0.5, 1.0});

        private final DensityStep.FeatureDensity density = new DensityStep.FeatureDensity(x0, data);

        @Test
        public void pIsThePdfTimesTheRangeOfTheTrainingValues() {
            // when
            final double probability = density.probability(0.4);

            // then: the range is 1, every training value lies within x ± 5h
            final double sum = normalPdf(0.4, 0.0, 0.25) + normalPdf(0.4, 0.5, 0.25) + normalPdf(0.4, 1.0, 0.25);
            final double pdf = sum / 3.0;
            Assertions.assertEquals(pdf * 1.0, probability, 1e-12);
            Assertions.assertTrue(probability < 1.0);
        }

        @Test
        public void pDoesNotDependOnTheUnitOfTheFeature() {
            // given: the same data in a unit 10 times smaller
            final KernelDensityData scaledData = new KernelDensityData(2.5, new double[] {0.0, 5.0, 10.0});
            final DensityStep.FeatureDensity scaled = new DensityStep.FeatureDensity(x0, scaledData);

            // when
            final double probability = density.probability(0.4);
            final double scaledProbability = scaled.probability(4.0);

            // then
            Assertions.assertEquals(probability, scaledProbability, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a density above 1 / range")
    class DensityAboveTheUniformDensity {
        @Test
        public void pIsCappedAtOne() {
            // given: h = 0.01 gives the density 13.3 at the training value 0.5, the range is 1
            final KernelDensityData data = new KernelDensityData(0.01, new double[] {0.0, 0.5, 1.0});
            final DensityStep.FeatureDensity density = new DensityStep.FeatureDensity(x0, data);

            // when
            final double probability = density.probability(0.5);

            // then
            Assertions.assertEquals(1.0, probability);
        }
    }

    @Nested
    @DisplayName("given a source-based step with the inputs x:1 and x:0, in this order")
    class TwoInputs {
        private final Space inputs = space.subSpace(List.of(x1, x0));

        /**
         * x:0 has the training values in [−1, 1], x:1 those in [3, 7].
         */
        private final Map<EStructuralFeature, GaussianDensityData> densities = Map.of(
                x0, new GaussianDensityData(new GaussianDistribution(0.0, 1.0), -1.0, 1.0),
                x1, new GaussianDensityData(new GaussianDistribution(5.0, 2.0), 3.0, 7.0));

        private final List<String> restored = new ArrayList<>();

        private List<DensityStep.FeatureDensity> densities() {
            return DensityStep.densitiesOf(inputs,
                                           feature -> List.<Parameter>of(),
                                           (feature, information) -> {
                                               restored.add(feature.getName());
                                               return densities.get(feature);
                                           });
        }

        @Test
        public void theDensitiesFollowTheOrderOfTheModel() {
            // when
            final List<DensityStep.FeatureDensity> result = densities();

            // then
            final List<EStructuralFeature> features = result.stream()
                                                            .map(DensityStep.FeatureDensity::feature)
                                                            .toList();
            Assertions.assertEquals(List.of(x1, x0), features);
            Assertions.assertEquals(List.of("x:1", "x:0"), restored);
        }

        @Test
        public void pIsTheGeometricMeanOfPerInputPaperForms() {
            // given
            final TypedEObject candidate = space.newEObject();
            candidate.eSet(x0, 0.5);
            candidate.eSet(x1, 4.0);

            // when
            final double probability = DensityStep.sourceBasedProbability(densities(), candidate);

            // then: x:1 first with the range 4, then x:0 with the range 2
            final double first = Math.pow(normalPdf(4.0, 5.0, 2.0) * 4.0, 0.5);
            final double second = Math.pow(normalPdf(0.5, 0.0, 1.0) * 2.0, 0.5);
            Assertions.assertEquals(first * second, probability, 1e-15);
        }
    }

    @Nested
    @DisplayName("given a model without the information of the step")
    class MissingInformation {
        @Test
        public void restoringNamesTheFeature() {
            // given
            final Space inputs = space.subSpace(List.of(x0));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> DensityStep.densitiesOf(inputs, feature -> List.of(), GaussianDensityData::restore));

            // then
            Assertions.assertTrue(e.getMessage().contains("'x:0'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a model with the outputs y:0 and x:1, of which only y:0 is a goal and has density data")
    class OutputThatIsNoGoal {
        private final Space outputs = space.subSpace(List.of(y, x1));

        private final GaussianDensityData density = new GaussianDensityData(new GaussianDistribution(0.0, 1.0), -1.0,
                                                                            1.0);

        @Test
        public void theOutputWithoutDensityDataDoesNotStopTheRun() {
            // given: the model stores the density of y:0 only
            final Set<String> adaptedGoals = Set.of("y:0");
            final List<Parameter> information = new ArrayList<>();
            density.attachTo(information::add);

            // when
            final List<DensityStep.FeatureDensity> densities = DensityStep.densitiesOfGoals(
                    outputs, adaptedGoals, feature -> feature == y ? information : List.<Parameter>of(),
                    GaussianDensityData::restore);

            // then
            final List<EStructuralFeature> features = densities.stream()
                                                               .map(DensityStep.FeatureDensity::feature)
                                                               .toList();
            Assertions.assertEquals(List.of(y), features);
        }
    }

    @Nested
    @DisplayName("given a step of the kind 'both' on a surrogate without stored information whose output is no goal")
    class NoAdaptedGoal {
        private final EAttribute modelInput = attribute("x:0");

        private final EAttribute modelOutput = attribute("y:0");

        private final EAttribute z = attribute("z");

        private final Space data = space(modelInput, modelOutput, z);

        /**
         * A model with the input x:0 and the output y:0 that predicts nothing.
         */
        private final class Silent extends ModelFunction {
            private Silent() {
                super("silent", data.subSpace(List.of(modelInput)), data.subSpace(List.of(modelOutput)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            }
        }

        @Test
        public void theStepAdaptsNoGoalAndReadsNothing() throws ReflectiveOperationException {
            // given: the goal z is no output of the model, and the surrogate has no reader for density data
            final ModelFunctionData surrogate = new ModelFunctionData(new Silent(), Optional.empty(), Optional.empty());
            final DensityStep step = new DensityStep((feature, information) -> {
                throw new AssertionError("The step restores the density of '" + feature.getName() + "'.");
            }) {
                @Override
                protected ModelFunctionData surrogate() {
                    return surrogate;
                }
            };
            final Field kind = DensityStep.class.getDeclaredField("kind");
            kind.setAccessible(true);
            kind.set(step, DensityStep.Kind.BOTH);
            final List<Goal> goals = List.of(new Goal.Minimise(z));

            // when
            final Set<String> adaptedGoals = step.prepare(goals);

            // then
            Assertions.assertEquals(Set.of(), adaptedGoals);
        }
    }

    @Nested
    @DisplayName("given a model with a constant input and a source-based step")
    class ConstantInput {
        @Test
        public void theStartStopsNamingTheFeature() {
            // given
            final KernelDensityData constant = new KernelDensityData(0.5, new double[] {3.0, 3.0, 3.0});
            final KernelDensityData varying = new KernelDensityData(0.5, new double[] {1.0, 2.0, 3.0});
            final List<DensityStep.FeatureDensity> densities = List.of(new DensityStep.FeatureDensity(x1, varying),
                                                                       new DensityStep.FeatureDensity(x0, constant));
            final String step = "'kernel-density' with the kind 'source-based'";

            // when
            final Executable start = () -> DensityStep.requireNoConstantFeature(densities, "svr", step);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, start);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("the feature 'x:0'"), message);
            Assertions.assertTrue(message.contains("surrogate model 'svr'"), message);
            Assertions.assertTrue(message.contains(step), message);
        }

        @Test
        public void varyingFeaturesAreAccepted() {
            // given
            final KernelDensityData varying = new KernelDensityData(0.5, new double[] {1.0, 2.0, 3.0});
            final List<DensityStep.FeatureDensity> densities = List.of(new DensityStep.FeatureDensity(x0, varying));

            // when
            final Executable start = () -> DensityStep.requireNoConstantFeature(densities, "svr", "the step");

            // then
            Assertions.assertDoesNotThrow(start);
        }
    }

    @Nested
    @DisplayName("given a model with a constant output and a target-based step")
    class ConstantOutput {
        @Test
        public void theStartStopsNamingTheFeature() {
            // given
            final GaussianDistribution distribution = GaussianDistribution.fit(new double[] {2.0, 2.0});
            final GaussianDensityData constant = new GaussianDensityData(distribution, 2.0, 2.0);
            final List<DensityStep.FeatureDensity> densities = List.of(new DensityStep.FeatureDensity(y, constant));
            final String step = "'gaussian-density' with the kind 'target-based'";

            // when
            final Executable start = () -> DensityStep.requireNoConstantFeature(densities, "svr", step);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, start);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("the feature 'y:0'"), message);
            Assertions.assertTrue(message.contains(step), message);
        }
    }

    @Nested
    @DisplayName("given a target-based step after another step")
    class AfterAnotherStep {
        private final KernelDensityData data = new KernelDensityData(0.25, new double[] {0.0, 0.5, 1.0});

        private final DensityStep.FeatureDensity density = new DensityStep.FeatureDensity(y, data);

        @Test
        public void theDensityIsEvaluatedAtThePrediction() {
            // given: the surrogate predicts 0.4, the previous step changed the value to 3
            final FitnessContext context = contextWithPrediction(0.4);
            final Goal goal = new Goal.Minimise(y);
            final double previouslyAdapted = 3.0;
            final DensityStep.Probability probabilities = targetBased(density);

            // when
            final double probability = probabilities.of(context, goal);
            final double adapted = DensityStep.adapt(previouslyAdapted, probability, 1.0, 2.0);

            // then
            final double atThePrediction = density.probability(0.4);
            final double atTheAdaptedValue = density.probability(previouslyAdapted);
            final double expected = 3.0 * atThePrediction + (1 - atThePrediction) / Math.pow(atThePrediction, 2);
            Assertions.assertEquals(atThePrediction, probability);
            Assertions.assertNotEquals(atTheAdaptedValue, probability);
            Assertions.assertEquals(expected, adapted, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a target goal")
    class TargetGoal {
        private final KernelDensityData data = new KernelDensityData(0.25, new double[] {0.0, 0.5, 1.0});

        private final DensityStep.FeatureDensity density = new DensityStep.FeatureDensity(y, data);

        @Test
        public void theDistanceIsAdaptedWithPAtThePrediction() {
            // given: the prediction 0.4 and the target 0.9, with every distance of the optimisation core
            final FitnessContext context = contextWithPrediction(0.4);
            final List<TargetDistance> distances = List.of(new AbsoluteDistance(), new SquaredDistance(),
                                                           new RelativeDistance(1.0));
            final DensityStep.Probability probabilities = targetBased(density);
            final double atThePrediction = density.probability(0.4);

            for(final TargetDistance distance : distances) {
                final Goal.Target goal = new Goal.Target(y, 0.9, distance);
                final double canonical = goal.distanceOf(0.4);
                final String name = distance.getClass().getSimpleName();

                // when
                final double probability = probabilities.of(context, goal);
                final double adapted = DensityStep.adapt(canonical, probability, 1.0, 2.0);

                // then
                final double expected = canonical * atThePrediction
                                        + (1 - atThePrediction) / Math.pow(atThePrediction, 2);
                Assertions.assertEquals(atThePrediction, probability, name);
                Assertions.assertEquals(expected, adapted, 1e-12, name);
            }
        }
    }

    @Nested
    @DisplayName("given a maximise goal")
    class MaximiseGoal {
        @Test
        public void aSmallerProbabilityGivesABetterFitness() {
            // given: the maximised prediction 4
            final Goal maximise = new Goal.Maximise(y);
            final double adaptedReliable = DensityStep.adapt(4.0, 1.0, 1.0, 2.0);
            final double adaptedUnreliable = DensityStep.adapt(4.0, 0.25, 1.0, 2.0);
            final double adaptedUnseen = DensityStep.adapt(4.0, 0.0, 1.0, 2.0);

            // when
            final double reliable = DirectionStep.toCanonical(maximise, adaptedReliable);
            final double unreliable = DirectionStep.toCanonical(maximise, adaptedUnreliable);
            final double unseen = DirectionStep.toCanonical(maximise, adaptedUnseen);

            // then: the effect is inverted, and the canonical fitness of p = 0 is −∞, the best value
            Assertions.assertEquals(-4.0, reliable);
            Assertions.assertEquals(-13.0, unreliable, 1e-12);
            Assertions.assertEquals(Double.NEGATIVE_INFINITY, unseen);
        }
    }
}
