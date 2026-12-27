package de.evoal.surrogate.adaption.interval;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import smile.base.svm.SVR;
import smile.math.kernel.GaussianKernel;
import smile.regression.KernelMachine;

import de.evoal.core.api.reproducibility.ReproducibilityNote;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.fitness.DirectionStep;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.main.fitness.AbsoluteDistance;
import de.evoal.optimisation.main.fitness.RelativeDistance;
import de.evoal.optimisation.main.fitness.SquaredDistance;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.function.PredictiveStandardDeviation;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

/**
 * The interval formula is kept from the former decorator until #288 is decided. The widths of the three sources of the
 *   interval, the quantile of the attribute {@code 'confidence-level'} and the goals the step adapts.
 */
public class PredictionIntervalStepTest {
    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    private static Space space(final EAttribute... attributes) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(attributes));

        final EPackage pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("test");
        pkg.setNsURI("http://www.evoal.de/test/prediction-interval");
        pkg.getEClassifiers().add(type);

        return new Space(type);
    }

    @Nested
    @DisplayName("given the value 3 and the width 4")
    class Formula {
        @Test
        public void theFormulaDividesTwiceTheSquareByTheWidth() {
            // when
            final double adapted = PredictionIntervalStep.adapt(3.0, 4.0);

            // then: 2 * 3^2 / 4
            Assertions.assertEquals(4.5, adapted);
        }

        @Test
        public void theSignOfTheValueIsLost() {
            // when
            final double adaptedPositive = PredictionIntervalStep.adapt(3.0, 4.0);
            final double adaptedNegative = PredictionIntervalStep.adapt(-3.0, 4.0);

            // then
            Assertions.assertEquals(adaptedPositive, adaptedNegative);
        }
    }

    @Nested
    @DisplayName("given the value 0 or the width 0")
    class Zero {
        @Test
        public void theValue0Gives0ForTheWidth0() {
            // when
            final double adapted = PredictionIntervalStep.adapt(0.0, 0.0);

            // then: the limit of 2 v^2 / w for v -> 0, not NaN
            Assertions.assertEquals(0.0, adapted);
        }

        @Test
        public void theValue0Gives0ForAPositiveWidth() {
            // when
            final double adapted = PredictionIntervalStep.adapt(0.0, 4.0);

            // then
            Assertions.assertEquals(0.0, adapted);
        }

        @Test
        public void anotherValueGivesInfinityForTheWidth0() {
            // when
            final double adapted = PredictionIntervalStep.adapt(3.0, 0.0);

            // then
            Assertions.assertEquals(Double.POSITIVE_INFINITY, adapted);
        }
    }

    @Nested
    @DisplayName("given a surrogate with a predictive standard deviation of 2 + x")
    class StandardDeviation {
        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final Space data = space(x, y);

        /**
         * A model with input x and output y whose standard deviation at x is 2 + x.
         */
        private final class Deviating extends ModelFunction implements PredictiveStandardDeviation {
            private Deviating() {
                super("deviating", data.subSpace(List.of(x)), data.subSpace(List.of(y)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            }

            @Override
            public double standardDeviation(final @NonNull TypedEObject input,
                                            final @NonNull EStructuralFeature output) {
                return 2.0 + input.eGetAsDouble(x);
            }
        }

        @Test
        public void theWidthIsTwiceTheQuantileTimesTheDeviation() {
            // given
            final Deviating model = new Deviating();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, 1.0);

            // when
            final double width = PredictionIntervalStep.standardDeviationWidth(model, model, pipeline, 2.0)
                                                       .of(candidate, "y");

            // then
            Assertions.assertEquals(2 * 2.0 * 3.0, width, 1e-12);
        }

        @Test
        public void theNativeLibrariesAreReported() {
            // given
            final Deviating model = new Deviating();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
            final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();
            final Set<String> goals = Set.of("y");

            // when
            PredictionIntervalStep.widthPerGoal(model, pipeline, 2.0, goals, reproducibility);

            // then
            final String reason = ReproducibilityProtocol.NATIVE_LIBRARIES;
            final ReproducibilityNote nativeLibraries = new ReproducibilityNote("prediction-interval", reason);

            Assertions.assertEquals(List.of(nativeLibraries), reproducibility.notes());
        }
    }

    @Nested
    @DisplayName("given steps after the prediction")
    class StepsAfterThePrediction {
        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final Space data = space(x, y);

        /**
         * A model with input x and output y that predicts 3 · x and whose standard deviation at x is 2 + x.
         */
        private final class Deviating extends ModelFunction implements PredictiveStandardDeviation {
            private Deviating() {
                super("deviating", data.subSpace(List.of(x)), data.subSpace(List.of(y)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
                final double prediction = 3.0 * input.eGetAsDouble(x);
                output.eSet(y, prediction);
            }

            @Override
            public double standardDeviation(final @NonNull TypedEObject input,
                                            final @NonNull EStructuralFeature output) {
                return 2.0 + input.eGetAsDouble(x);
            }
        }

        /**
         * @return The candidate with x doubled, as the steps before the prediction.
         */
        private TypedEObject doubled(final TypedEObject candidate) {
            final double doubledX = 2.0 * candidate.eGetAsDouble(x);
            final TypedEObject prepared = data.newEObject();
            prepared.eSet(x, doubledX);

            return prepared;
        }

        @Test
        public void theDeviationIsScaledByTheSlopeAtThePredictionOfThePreparedCandidate() {
            // given: the preparation doubles x, the slope of the steps after the prediction at y' is −y'
            final Deviating model = new Deviating();
            final ToDoubleBiFunction<EStructuralFeature, Double> negativeSlope = (output, value) -> -value;
            final ToDoubleBiFunction<TypedEObject, EStructuralFeature> slope =
                    (point, feature) -> PredictionIntervalStep.slopeAtPrediction(model, negativeSlope, point, feature);
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, 0.5);

            // when: the model sees x' = 1, predicts y' = 3 with σ' = 3, and the slope there is −3
            final double width = PredictionIntervalStep.standardDeviationWidth(model.getOutput(), model, this::doubled,
                                                                               slope, 2.0)
                                                       .of(candidate, "y");

            // then: 2 · z · |−3| · 3
            Assertions.assertEquals(2 * 2.0 * 3.0 * 3.0, width, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a multi-model whose k-nearest-neighbour output is no goal")
    class OutputWithoutInterval {
        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final EAttribute k = attribute("k");

        private final Space data = space(x, y, k);

        private final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();

        /**
         * A model with input x and outputs y and k that gives the standard deviation 2 only for y, as a multi-model
         *   of a Gaussian process for y and k-nearest neighbours for k.
         */
        private final class Partial extends ModelFunction implements PredictiveStandardDeviation {
            private Partial() {
                super("partial", data.subSpace(List.of(x)), data.subSpace(List.of(y, k)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            }

            @Override
            public boolean providesStandardDeviation(final @NonNull EStructuralFeature output) {
                return output == y;
            }

            @Override
            public double standardDeviation(final @NonNull TypedEObject input,
                                            final @NonNull EStructuralFeature output) {
                return 2.0;
            }
        }

        @Test
        public void theOutputWithoutIntervalIsIgnored() {
            // given
            final Partial model = new Partial();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, 1.0);
            final Set<String> goals = Set.of("y");

            // when
            final double width = PredictionIntervalStep.widthPerGoal(model, pipeline, 2.0, goals, reproducibility)
                                                       .of(candidate, "y");

            // then
            Assertions.assertEquals(2 * 2.0 * 2.0, width, 1e-12);
        }

        @Test
        public void theStartStopsNamingTheGoal() {
            // given: k is a goal too
            final Partial model = new Partial();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
            final Set<String> goals = Set.of("y", "k");

            // when
            final Executable start = () -> PredictionIntervalStep.widthPerGoal(model, pipeline, 2.0, goals,
                                                                               reproducibility);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, start);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("none for the goal 'k'"), message);
        }
    }

    @Nested
    @DisplayName("given a surrogate without stored information whose output is no goal")
    class NoAdaptedGoal {
        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final EAttribute z = attribute("z");

        private final Space data = space(x, y, z);

        private final List<Goal> goals = List.of(new Goal.Minimise(z));

        /**
         * A model with input x and output y that gives no interval.
         */
        private final class Plain extends ModelFunction {
            private Plain() {
                super("plain", data.subSpace(List.of(x)), data.subSpace(List.of(y)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            }
        }

        @Test
        public void anSvrAdaptsNoGoalAndReadsNothing() {
            // given: the goal z is no output of the SVR, and the surrogate has no reader for prediction error data
            final PredictionIntervalStep step = stepOn(svr());

            // when
            final Set<String> adaptedGoals = step.prepare(goals);

            // then
            Assertions.assertEquals(Set.of(), adaptedGoals);
        }

        @Test
        public void aSurrogateWithoutIntervalStopsTheStart() {
            // given: the surrogate predicts no interval, provides no standard deviation and is no SVR
            final Plain model = new Plain();
            final PredictionIntervalStep step = stepOn(model);

            // when
            final Executable start = () -> step.prepare(goals);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, start);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("requires a surrogate with a prediction interval"), message);
            Assertions.assertTrue(message.contains("'" + model.getClass().getName() + "'"), message);
        }

        /**
         * @return A step on the model without stored information.
         */
        private PredictionIntervalStep stepOn(final ModelFunction model) {
            final ModelFunctionData surrogate = new ModelFunctionData(model, Optional.empty(), Optional.empty());

            return new PredictionIntervalStep() {
                @Override
                protected ModelFunctionData surrogate() {
                    return surrogate;
                }
            };
        }

        /**
         * @return An SVR with the input x and the output y.
         */
        private KernelBasedSVRFunction svr() {
            final double[][] inputs = {{0.0}, {0.5}, {1.0}};
            final double[] outputs = {0.0, 1.0, 0.0};
            final SVR<double[]> learner = new SVR<>(new GaussianKernel(0.5), 0.1, 10.0, 0.001);
            final KernelMachine<double[]> machine = learner.fit(inputs, outputs);
            final Space input = data.subSpace(List.of(x));
            final Space output = data.subSpace(List.of(y));

            return new KernelBasedSVRFunction(input, output, Map.of(), machine, 10.0);
        }
    }

    @Nested
    @DisplayName("given a target goal with 'distance'")
    class AbsoluteDistanceGoal {
        private final EAttribute y = attribute("y");

        private final Goal.Target goal = new Goal.Target(y, 1.0, new AbsoluteDistance());

        @Test
        public void theGoalIsAccepted() {
            // given
            final List<Goal> goals = List.of(goal);
            final Set<String> adaptedGoals = Set.of("y");

            // when
            final Executable start = () -> PredictionIntervalStep.requireAbsoluteDistances(goals, adaptedGoals);

            // then
            Assertions.assertDoesNotThrow(start);
        }

        @Test
        public void theAdaptedValueIsTwiceTheSquaredDistanceOverTheWidth() {
            // given: the prediction 3 has the distance 2 from the target 1
            final double distance = goal.distanceOf(3.0);

            // when
            final double adapted = PredictionIntervalStep.adapt(distance, 4.0);

            // then: 2 · 2² / 4, eq. (24) of Plump et al. (2021)
            Assertions.assertEquals(2.0, adapted);
        }
    }

    @Nested
    @DisplayName("given a target goal with 'squared-distance'")
    class SquaredDistanceGoal {
        private final EAttribute y = attribute("y");

        private final Goal goal = new Goal.Target(y, 1.0, new SquaredDistance());

        @Test
        public void theStartStopsNamingTheGoalAndTheDistance() {
            // given
            final List<Goal> goals = List.of(goal);
            final Set<String> adaptedGoals = Set.of("y");

            // when
            final Executable start = () -> PredictionIntervalStep.requireAbsoluteDistances(goals, adaptedGoals);

            // then
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, start);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("target goal of 'y'"), message);
            Assertions.assertTrue(message.contains("it has 'squared-distance'"), message);
            Assertions.assertTrue(message.contains("unit of the output"), message);
        }

        @Test
        public void aGoalThatIsNotAdaptedIsNotChecked() {
            // given: y is no output of the surrogate
            final List<Goal> goals = List.of(goal);
            final Set<String> adaptedGoals = Set.of();

            // when
            final Executable start = () -> PredictionIntervalStep.requireAbsoluteDistances(goals, adaptedGoals);

            // then
            Assertions.assertDoesNotThrow(start);
        }
    }

    @Nested
    @DisplayName("given a target goal with 'relative-distance'")
    class RelativeDistanceGoal {
        private final EAttribute y = attribute("y");

        private final Goal goal = new Goal.Target(y, 1.0, new RelativeDistance(1.0));

        @Test
        public void theStartStopsNamingTheGoalAndTheDistance() {
            // given
            final List<Goal> goals = List.of(goal);
            final Set<String> adaptedGoals = Set.of("y");

            // when
            final Executable start = () -> PredictionIntervalStep.requireAbsoluteDistances(goals, adaptedGoals);

            // then
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, start);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("target goal of 'y'"), message);
            Assertions.assertTrue(message.contains("it has 'relative-distance'"), message);
        }
    }

    @Nested
    @DisplayName("given a maximise goal")
    class MaximiseGoal {
        private final EAttribute y = attribute("y");

        @Test
        public void theEffectOfTheWidthIsInvertedAgainstAMinimiseGoal() {
            // given: the prediction 3 with a narrow and a wide interval
            final Goal minimise = new Goal.Minimise(y);
            final Goal maximise = new Goal.Maximise(y);
            final double narrow = PredictionIntervalStep.adapt(3.0, 4.0);
            final double wide = PredictionIntervalStep.adapt(3.0, 9.0);

            // when
            final double minimisedNarrow = DirectionStep.toCanonical(minimise, narrow);
            final double minimisedWide = DirectionStep.toCanonical(minimise, wide);
            final double maximisedNarrow = DirectionStep.toCanonical(maximise, narrow);
            final double maximisedWide = DirectionStep.toCanonical(maximise, wide);

            // then: the wide interval gives the better (smaller) fitness for minimise, the worse one for maximise
            Assertions.assertTrue(minimisedWide < minimisedNarrow);
            Assertions.assertTrue(maximisedWide > maximisedNarrow);
        }
    }

    @Nested
    @DisplayName("given a surrogate that predicts the interval [x − 1, x + 2]")
    class OwnInterval {
        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final Space data = space(x, y);

        /**
         * A model with input x and output y whose interval at x is [x − 1, x + 2].
         */
        private final class Bounded extends ModelFunction implements PredictionInterval {
            private Bounded() {
                super("bounded", data.subSpace(List.of(x)), data.subSpace(List.of(y)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            }

            @Override
            public Interval interval(final @NonNull TypedEObject input, final @NonNull EStructuralFeature output) {
                return new Interval(input.eGetAsDouble(x) - 1.0, input.eGetAsDouble(x) + 2.0);
            }

            @Override
            public double coverage(final @NonNull EStructuralFeature output) {
                return 0.9;
            }
        }

        private TypedEObject candidate(final double value) {
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, value);

            return candidate;
        }

        @Test
        public void withoutStepsAfterThePredictionTheWidthIsTheModelsWidth() {
            // given
            final Bounded model = new Bounded();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);

            // when
            final double width = PredictionIntervalStep.intervalWidth(model, model, pipeline)
                                                       .of(candidate(1.0), "y");

            // then
            Assertions.assertEquals(3.0, width);
        }

        @Test
        public void theBoundsAreRestoredAtThePreparedCandidate() {
            // given: the preparation doubles x, the steps after the prediction compute exp(y')
            final Bounded model = new Bounded();

            // when: the model sees x' = 1 and predicts [0, 3]
            final double width = PredictionIntervalStep.intervalWidth(model.getOutput(), model,
                                                                      point -> candidate(2.0 * point.eGetAsDouble(x)),
                                                                      (feature, value) -> Math.exp(value))
                                                       .of(candidate(0.5), "y");

            // then
            Assertions.assertEquals(Math.exp(3.0) - Math.exp(0.0), width, 1e-12);
        }

        @Test
        public void aDecreasingStepGivesAPositiveWidth() {
            // given: the steps after the prediction compute −10 · y'
            final Bounded model = new Bounded();

            // when
            final double width = PredictionIntervalStep.intervalWidth(model.getOutput(), model, candidate -> candidate,
                                                                      (feature, value) -> -10.0 * value)
                                                       .of(candidate(1.0), "y");

            // then
            Assertions.assertEquals(30.0, width, 1e-12);
        }

        @Nested
        @DisplayName("given a gradient-boosting source and another 'confidence-level'")
        class OtherConfidenceLevel {
            @Test
            public void theWidthOfTheModelIsUnchanged() {
                // given
                final Bounded model = new Bounded();
                final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
                final double lowQuantile = PredictionIntervalStep.quantileOf(0.5);
                final double highQuantile = PredictionIntervalStep.quantileOf(0.99);

                final Set<String> goals = Set.of("y");
                final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();

                // when
                final double lowWidth = PredictionIntervalStep.widthPerGoal(model, pipeline, lowQuantile, goals,
                                                                            reproducibility)
                                                              .of(candidate(1.0), "y");
                final double highWidth = PredictionIntervalStep.widthPerGoal(model, pipeline, highQuantile, goals,
                                                                             reproducibility)
                                                               .of(candidate(1.0), "y");

                // then
                Assertions.assertEquals(3.0, lowWidth);
                Assertions.assertEquals(3.0, highWidth);
            }

            @Test
            public void theNativeLibrariesAreNotReported() {
                // given
                final Bounded model = new Bounded();
                final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
                final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();
                final Set<String> goals = Set.of("y");

                // when
                PredictionIntervalStep.widthPerGoal(model, pipeline, 2.0, goals, reproducibility);

                // then
                Assertions.assertEquals(List.of(), reproducibility.notes());
            }
        }
    }

    @Nested
    @DisplayName("given the default 'confidence-level' 0.95 of the DL")
    class DefaultConfidenceLevel {
        @Test
        public void theFactorIsTheQuantileOf0975() {
            // when
            final double quantile = PredictionIntervalStep.quantileOf(0.95);

            // then: Φ⁻¹(0.975)
            Assertions.assertEquals(1.959963984540054, quantile, 1e-12);
        }
    }

    @Nested
    @DisplayName("given 'confidence-level' := 0.9")
    class ConfidenceLevelOf09 {
        /**
         * Φ⁻¹(0.95).
         */
        private static final double Z = 1.6448536269514715;

        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final Space data = space(x, y);

        private final double quantile = PredictionIntervalStep.quantileOf(0.9);

        /**
         * A model with input x and output y whose standard deviation is 3.
         */
        private final class Deviating extends ModelFunction implements PredictiveStandardDeviation {
            private Deviating() {
                super("deviating", data.subSpace(List.of(x)), data.subSpace(List.of(y)));
            }

            @Override
            public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
            }

            @Override
            public double standardDeviation(final @NonNull TypedEObject input,
                                            final @NonNull EStructuralFeature output) {
                return 3.0;
            }
        }

        @Test
        public void theFactorIs1645OnTheGaussianProcessPath() {
            // given
            final Deviating model = new Deviating();
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, 1.0);

            // when
            final double width = PredictionIntervalStep.standardDeviationWidth(model, model, pipeline, quantile)
                                                       .of(candidate, "y");

            // then
            Assertions.assertEquals(2 * Z * 3.0, width, 1e-12);
        }

        @Test
        public void theFactorIs1645OnTheSvrPath() {
            // given: L(x) = o = (1/3, 1/3, 1/3), residuals 1, δ = 0 and σ̂²(x_i) = 1, so σ̂²(x) = 1 and the variance of
            // the estimator is 3 · 1/9
            final KernelBasedSVRFunction function = svr();
            final double[] third = new double[3];
            Arrays.fill(third, 1.0 / 3.0);
            final double[][] trainingInputs = {{0.0}, {0.5}, {1.0}};
            final double[] ones = {1.0, 1.0, 1.0};
            final double[] delta = new double[3];
            final double[][] weights = new double[3][3];
            final PredictiveErrorData errorData = new PredictiveErrorData(trainingInputs, ones, delta, ones, weights,
                                                                          third);
            final TypedEObject candidate = data.newEObject();
            candidate.eSet(x, 0.25);
            final PredictionPipeline pipeline = PredictionPipeline.implicit(function);

            // when
            final double width = errorData.width(candidate, "y", function, pipeline, quantile);

            // then
            Assertions.assertEquals(2 * Z * Math.sqrt(1.0 + 1.0 / 3.0), width, 1e-12);
        }

        /**
         * @return An SVR on x = 0, 0.5, 1 and y = 0, 1, 0, whose prediction the width does not use.
         */
        private KernelBasedSVRFunction svr() {
            final double[][] inputs = {{0.0}, {0.5}, {1.0}};
            final double[] outputs = {0.0, 1.0, 0.0};
            final SVR<double[]> learner = new SVR<>(new GaussianKernel(0.5), 0.1, 10.0, 0.001);
            final KernelMachine<double[]> machine = learner.fit(inputs, outputs);
            final Space input = data.subSpace(List.of(x));
            final Space output = data.subSpace(List.of(y));

            return new KernelBasedSVRFunction(input, output, Map.of(), machine, 10.0);
        }
    }
}
