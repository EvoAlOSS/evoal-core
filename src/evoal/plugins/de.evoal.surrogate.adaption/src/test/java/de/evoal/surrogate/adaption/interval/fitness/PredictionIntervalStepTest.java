package de.evoal.surrogate.adaption.interval.fitness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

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

import smile.base.svm.SVR;
import smile.math.kernel.GaussianKernel;
import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.PredictionInterval;
import de.evoal.surrogate.api.function.PredictionPipeline;
import de.evoal.surrogate.api.function.PredictiveStandardDeviation;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;

import de.evoal.surrogate.adaption.interval.model.PredictiveErrorData;

/**
 * The interval formula is kept from the former decorator until #288 is decided. The widths of the three sources of the
 *   interval and the quantile of the attribute {@code 'confidence-level'}.
 */
public class PredictionIntervalStepTest {
    @Test
    public void theFormulaDividesTwiceTheSquareByTheWidth() {
        // 2 * 3^2 / 4
        Assertions.assertEquals(4.5, PredictionIntervalStep.adapt(3.0, 4.0));
    }

    @Test
    public void theSignOfTheValueIsLost() {
        Assertions.assertEquals(PredictionIntervalStep.adapt(3.0, 4.0), PredictionIntervalStep.adapt(-3.0, 4.0));
    }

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

                // when
                final double lowWidth = PredictionIntervalStep.widthPerOutput(model, pipeline, lowQuantile)
                                                              .of(candidate(1.0), "y");
                final double highWidth = PredictionIntervalStep.widthPerOutput(model, pipeline, highQuantile)
                                                               .of(candidate(1.0), "y");

                // then
                Assertions.assertEquals(3.0, lowWidth);
                Assertions.assertEquals(3.0, highWidth);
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
