package de.evoal.surrogate.api.function;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.MockedStatic;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineStep;
import de.evoal.models.v202704.pipeline.Step;

import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.main.multi.MultiModelFunction;
import de.evoal.surrogate.main.pipeline.ModelPredictionComponent;

/**
 * A prediction needs every input and sets every output of the model, so that an input without a value
 *   and an output that the model leaves out are errors instead of the default 0.0. The prediction
 *   pipeline prepares the inputs and restores the outputs with the parameters that learning fitted or
 *   the configuration states, and never fits them.
 */
public class PredictionPipelineTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();

    private EAttribute x;
    private EAttribute y0;
    private EAttribute y1;
    private Space input;
    private Space output;

    /**
     * A model that writes the given values to the first outputs and leaves the others out.
     */
    private final class Constant extends ModelFunction {
        private final List<Double> values;

        Constant(final List<Double> values) {
            super("de.evoal.test.ml.constant", PredictionPipelineTest.this.input, PredictionPipelineTest.this.output);
            this.values = values;
        }

        @Override
        public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
            int i = 0;
            for(final EStructuralFeature feature : output) {
                if(i < values.size()) {
                    out.eSet(feature, values.get(i++));
                }
            }
        }
    }

    @BeforeEach
    void setUp() {
        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        data.setName("data" + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(data);
        x = attribute(data, "x:0");
        y0 = attribute(data, "y:0");
        y1 = attribute(data, "y:1");

        final Space space = new Space(data);
        input = space.subSpace(List.of(x));
        output = space.subSpace(List.of(y0, y1));
    }

    /**
     * @return An attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute attribute(final EClass type, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);
        type.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private TypedEObject candidate() {
        final TypedEObject candidate = input.newEObject();
        candidate.eSet(x, 1.0);

        return candidate;
    }

    @Nested
    @DisplayName("given a model that predicts every output")
    class EveryOutput {
        @Test
        public void aPredictedZeroCountsAsSet() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(new Constant(List.of(0.0, 2.0)));
            final TypedEObject result = output.newEObject();

            // when
            pipeline.predict(candidate(), result);

            // then
            Assertions.assertTrue(result.eIsSet(y0));
            Assertions.assertEquals(0.0, result.eGetAsDouble(y0));
            Assertions.assertEquals(2.0, result.eGetAsDouble(y1));
        }
    }

    @Nested
    @DisplayName("given a model that leaves an output out")
    class MissingOutput {
        /**
         * @return The model that predicts y:0 only.
         */
        private ModelFunction model() {
            return new Constant(List.of(1.0));
        }

        @Test
        public void thePredictionNamesTheModelAndTheOutput() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model());

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> pipeline.predict(candidate(), output.newEObject()));

            // then
            Assertions.assertTrue(e.getMessage().contains("'de.evoal.test.ml.constant'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }

        @Test
        public void theModelPredictionStepFailsRightAfterTheModel() {
            // given: the steps after the prediction would set the output, so the step checks it
            final ModelPredictionComponent step = step(model());
            final TypedEObject row = row();

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> step.apply(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an object that already holds the outputs before the prediction")
    class OutputsSetBefore {
        @Test
        public void anOutputThatTheModelDoesNotWriteIsAnError() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(new Constant(List.of(1.0)));
            final TypedEObject result = output.newEObject();
            result.eSet(y0, 5.0);
            result.eSet(y1, 5.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> pipeline.predict(candidate(), result));

            // then
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }

        @Test
        public void theModelPredictionStepFailsForARowWithTheOutput() {
            // given: a row of the training data holds y:1, the model does not write it
            final ModelPredictionComponent step = step(new Constant(List.of(1.0)));
            final TypedEObject row = row();
            row.eSet(y1, 5.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> step.apply(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }

        @Test
        public void aModelThatWritesEveryOutputReplacesTheValues() {
            // given
            final ModelPredictionComponent step = step(new Constant(List.of(1.0, 2.0)));
            final TypedEObject row = row();
            row.eSet(y0, 5.0);
            row.eSet(y1, 5.0);

            // when
            step.apply(row);

            // then
            Assertions.assertEquals(1.0, row.eGetAsDouble(y0));
            Assertions.assertEquals(2.0, row.eGetAsDouble(y1));
            Assertions.assertEquals(1.0, row.eGetAsDouble(x));
        }
    }

    @Nested
    @DisplayName("given an input without a value")
    class MissingInput {
        private static final String MESSAGE = "The model 'de.evoal.test.ml.constant' cannot predict, because these "
                                              + "input features have no value: x:0.";

        private final PipelineSteps steps = new PipelineSteps();

        @Test
        public void anInputOfZeroHasAValue() {
            // given
            final PredictionPipeline pipeline = stored();
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, 0.0);
            final TypedEObject result = output.newEObject();

            // when
            pipeline.predict(candidate, result);

            // then
            final double prediction = result.eGetAsDouble(y0);
            Assertions.assertEquals(2.0, prediction);
        }

        /**
         * @return The pipeline of a model file that predicts 2 for y:0 and 5 for y:1 after a step without
         *   parameters, which would keep the 0.0 of an unset input.
         */
        private PredictionPipeline stored() {
            final ConcreteStep preparation = steps.preparation(PipelineSteps.TEST_PREPARATION, List.of(x), Map.of());
            final ConcreteStep prediction = steps.prediction();
            final PipelineDefinition definition = PipelineSteps.pipeline("predicting", preparation, prediction);
            final Space space = new Space(x.getEContainingClass());
            final ModelFunction model = new Constant(List.of(2.0, 5.0));

            try(final MockedStatic<BeanFactory> components = steps.components()) {
                return PredictionPipeline.of(definition, space, model);
            }
        }

        @Test
        public void thePredictionWithAStoredPipelineNamesTheModelAndTheInput() {
            // given
            final PredictionPipeline pipeline = stored();
            final TypedEObject candidate = input.newEObject();
            final TypedEObject result = output.newEObject();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.predict(candidate, result));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals(MESSAGE, message);
        }

        @Test
        public void thePredictionWithoutStoredPipelineNamesTheModelAndTheInput() {
            // given
            final ModelFunction model = new Constant(List.of(2.0, 5.0));
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model);
            final TypedEObject candidate = input.newEObject();
            final TypedEObject result = output.newEObject();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.predict(candidate, result));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals(MESSAGE, message);
        }

        @Test
        public void thePreparationNamesTheModelAndTheInput() {
            // given
            final PredictionPipeline pipeline = stored();
            final TypedEObject candidate = input.newEObject();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.prepare(candidate));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals(MESSAGE, message);
        }
    }

    @Nested
    @DisplayName("given a predicting use case with preparation steps")
    class ExecutablePipeline {
        private final PipelineSteps steps = new PipelineSteps();

        private final FittedParameters fitted = new FittedParameters();

        /**
         * @return The values of an attribute of the step.
         */
        private static Object valueOf(final Step step, final String attribute) {
            final EObject configuration = ((ConcreteStep) step).getConfiguration();

            return configuration.eGet(configuration.eClass().getEStructuralFeature(attribute));
        }

        @Test
        public void theFittedParametersAreFilledIntoACopy() {
            // given
            final ConcreteStep normalisation = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), Map.of());
            final PipelineDefinition preparation = PipelineSteps.pipeline("preparation", normalisation);
            final PipelineStep call = PipelineSteps.call(preparation);
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", call, steps.prediction());
            fitted.record(normalisation.getConfiguration(), Map.of("minimum", List.of(2.0), "maximum", List.of(4.0)));

            // when
            final PipelineDefinition executable = PredictionPipeline.executable(predicting, fitted, output);

            // then
            final PipelineStep copiedCall = (PipelineStep) executable.getSteps().getFirst();
            final Step copy = copiedCall.getDefinition().getSteps().getFirst();
            Assertions.assertEquals(List.of(2.0), valueOf(copy, "minimum"));
            Assertions.assertEquals(List.of(4.0), valueOf(copy, "maximum"));
            Assertions.assertEquals(List.of(), valueOf(normalisation, "minimum"));
        }

        @Test
        public void statedParametersAreKept() {
            // given
            final Map<String, List<Double>> stated = Map.of("minimum", List.of(0.0), "maximum", List.of(10.0));
            final ConcreteStep normalisation = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), stated);
            final ConcreteStep prediction = steps.prediction();
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", normalisation, prediction);

            // when
            final PipelineDefinition executable = PredictionPipeline.executable(predicting, fitted, output);

            // then
            final Step copy = executable.getSteps().getFirst();
            Assertions.assertEquals(List.of(0.0), valueOf(copy, "minimum"));
            Assertions.assertEquals(List.of(10.0), valueOf(copy, "maximum"));
        }

        @Test
        public void theStepsOfOutputsAreUndoneInReverseOrder() {
            // given
            final Map<String, List<Double>> minMax = Map.of("minimum", List.of(0.0), "maximum", List.of(10.0));
            final Map<String, List<Double>> zScore = Map.of("μ", List.of(100.0), "σ", List.of(10.0));
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting",
                    steps.preparation(PipelineSteps.MIN_MAX, List.of(x), minMax),
                    steps.preparation(PipelineSteps.Z_SCORE, List.of(y0), zScore),
                    steps.preparation(PipelineSteps.MIN_MAX, List.of(y0), minMax),
                    steps.prediction());

            // when
            final PipelineDefinition executable = PredictionPipeline.executable(predicting, fitted, output);

            // then
            final List<Step> all = executable.getSteps();
            final List<String> added = all.subList(4, all.size())
                                          .stream()
                                          .map(step -> ((ConcreteStep) step).getConfiguration())
                                          .map(configuration -> configuration.eClass().getName())
                                          .toList();
            Assertions.assertEquals(List.of("min-max-normalisation", "z-score-normalisation"), added);
            Assertions.assertEquals(true, valueOf(all.get(4), "inverse"));
            Assertions.assertEquals(true, valueOf(all.get(5), "inverse"));
            Assertions.assertEquals(false, valueOf(all.get(1), "inverse"));
        }

        @Test
        public void stepsThatLearningDidNotRunAreAnErrorWithTheirFeatures() {
            // given
            final ConcreteStep inputs = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), Map.of());
            final ConcreteStep outputs = steps.preparation(PipelineSteps.Z_SCORE, List.of(y0, y1), Map.of());
            final PipelineDefinition preparation = PipelineSteps.pipeline("preparation", inputs, outputs);
            final PipelineStep call = PipelineSteps.call(preparation);
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", call, steps.prediction());

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> PredictionPipeline.executable(predicting, fitted, output));

            // then
            Assertions.assertEquals("The prediction pipeline has preparation steps without parameters: "
                                    + "'min-max-normalisation' of [x:0] (minimum, maximum), "
                                    + "'z-score-normalisation' of [y:0, y:1] (μ, σ). Learning did not run them. "
                                    + "State them in 'specify preparation steps [...]', and run pipeline "
                                    + "'preparation' before every 'model-learner' and in predicting.", e.getMessage());
        }

        @Test
        public void anEqualCopyOfAFittedStepIsAnError() {
            // given: the parameters belong to the step that learning ran, not to its copy
            final ConcreteStep learned = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), Map.of());
            final ConcreteStep copy = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), Map.of());
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", copy, steps.prediction());
            fitted.record(learned.getConfiguration(), Map.of("minimum", List.of(2.0), "maximum", List.of(4.0)));

            // when, then
            Assertions.assertThrows(IllegalStateException.class,
                                    () -> PredictionPipeline.executable(predicting, fitted, output));
        }

        @Test
        public void stepsWithNothingToFitAreAccepted() {
            // given: a type without parameters, and a step without features
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting",
                    steps.preparation(PipelineSteps.TEST_PREPARATION, List.of(x), Map.of()),
                    steps.preparation(PipelineSteps.MIN_MAX, List.of(), Map.of()),
                    steps.prediction());

            // when
            final PipelineDefinition executable = PredictionPipeline.executable(predicting, fitted, output);

            // then
            Assertions.assertEquals(3, executable.getSteps().size());
        }

        @Test
        public void anEmptyPreparationIsAccepted() {
            // given
            final PipelineDefinition preparation = PipelineSteps.pipeline("preparation");
            final PipelineStep call = PipelineSteps.call(preparation);
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", call, steps.prediction());

            // when
            final PipelineDefinition executable = PredictionPipeline.executable(predicting, fitted, output);

            // then
            Assertions.assertEquals(2, executable.getSteps().size());
        }
    }

    @Nested
    @DisplayName("given an executable pipeline, as a model file stores it")
    class StoredPipeline {
        private final PipelineSteps steps = new PipelineSteps();

        /**
         * @return The pipeline of a model that predicts 2 for y:0 and 5 for y:1.
         */
        private PredictionPipeline instantiate(final Step... all) {
            final PipelineDefinition definition = PipelineSteps.pipeline("predicting", all);
            final Space space = new Space(x.getEContainingClass());
            final ModelFunction model = new Constant(List.of(2.0, 5.0));

            try(final MockedStatic<BeanFactory> components = steps.components()) {
                return PredictionPipeline.of(definition, space, model);
            }
        }

        /**
         * @return The pipeline that maps x:0 from [0, 10] to [0, 1] and restores y:0 with the mean 100
         *   and the standard deviation 10.
         */
        private PredictionPipeline normalising() {
            final Map<String, List<Double>> minMax = Map.of("minimum", List.of(0.0), "maximum", List.of(10.0));
            final Map<String, List<Double>> zScore = Map.of("μ", List.of(100.0), "σ", List.of(10.0));
            final ConcreteStep inverse = steps.preparation(PipelineSteps.Z_SCORE, List.of(y0), zScore);
            final EObject configuration = inverse.getConfiguration();
            configuration.eSet(configuration.eClass().getEStructuralFeature("inverse"), true);

            final ConcreteStep normalisation = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), minMax);

            return instantiate(normalisation, steps.prediction(), inverse);
        }

        @Test
        public void itPreparesTheInputsWithTheStoredParameters() {
            // when
            final TypedEObject prepared = normalising().prepare(candidate());

            // then
            Assertions.assertEquals(0.1, prepared.eGetAsDouble(x), 1e-12);
        }

        @Test
        public void itPredictsInTheOriginalUnit() {
            // given
            final TypedEObject result = output.newEObject();

            // when
            normalising().predict(candidate(), result);

            // then
            Assertions.assertEquals(120.0, result.eGetAsDouble(y0), 1e-12);
            Assertions.assertEquals(5.0, result.eGetAsDouble(y1), 1e-12);
        }

        @Test
        public void restoreUndoesTheStepsOfTheFeature() {
            // given
            final PredictionPipeline pipeline = normalising();

            // when, then
            Assertions.assertEquals(95.0, pipeline.restore(y0, -0.5), 1e-12);
            Assertions.assertEquals(-0.5, pipeline.restore(y1, -0.5), 1e-12);
        }

        @Test
        public void restoreKeepsTheValueWithoutStepsAfterThePrediction() {
            // given
            final PredictionPipeline pipeline = instantiate(steps.prediction());

            // when, then
            Assertions.assertEquals(-0.5, pipeline.restore(y0, -0.5));
        }

        @Test
        public void aStepWithoutParametersIsAnErrorWithItsFeatures() {
            // given
            final ConcreteStep unfitted = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), Map.of());

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> instantiate(unfitted, steps.prediction()));

            // then
            Assertions.assertEquals("The prediction pipeline has preparation steps without parameters: "
                                    + "'min-max-normalisation' of [x:0] (minimum, maximum). The model would fit them "
                                    + "on the first predicted row. Train it again.", e.getMessage());
        }

        @Test
        public void aStepWithSomeOfItsParametersIsAnErrorWithTheMissingOnes() {
            // given
            final Map<String, List<Double>> onlyMinimum = Map.of("minimum", List.of(0.0));
            final ConcreteStep incomplete = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), onlyMinimum);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> instantiate(incomplete, steps.prediction()));

            // then
            Assertions.assertTrue(e.getMessage().contains("'min-max-normalisation' of [x:0] (maximum)."),
                                  e.getMessage());
        }

        @Test
        public void stepsWithNothingToFitPredict() {
            // given: a type without parameters, and a step without features
            final PredictionPipeline pipeline = instantiate(
                    steps.preparation(PipelineSteps.TEST_PREPARATION, List.of(x), Map.of()),
                    steps.preparation(PipelineSteps.MIN_MAX, List.of(), Map.of()),
                    steps.prediction());
            final TypedEObject result = output.newEObject();

            // when
            pipeline.predict(candidate(), result);

            // then
            Assertions.assertEquals(2.0, result.eGetAsDouble(y0));
        }
    }

    @Nested
    @DisplayName("given a prepared input that is not a finite number")
    class NonFiniteInput {
        private final PipelineSteps steps = new PipelineSteps();

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void theModelPredictionStepNamesTheModelTheInputAndTheValue(final double value) {
            // given
            final ModelPredictionComponent step = step(new Constant(List.of(1.0, 2.0)));
            final TypedEObject row = row();
            row.eSet(x, value);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> step.apply(row));

            // then
            Assertions.assertEquals("The input 'x:0' of the model 'de.evoal.test.ml.constant' is " + value + ", but "
                                    + "the model needs a finite number. This may be a result of the data "
                                    + "preparation.", e.getMessage());
            Assertions.assertFalse(row.eIsSet(y0));
        }

        @Test
        public void aLogarithmOfZeroStopsThePrediction() {
            // given: the step turns the input 0 into -Infinity
            final ConcreteStep logarithm = steps.preparation(PipelineSteps.TEST_LOGARITHM, List.of(x), Map.of());
            final PipelineDefinition definition = PipelineSteps.pipeline("predicting", logarithm,
                                                                         steps.prediction());
            final Space space = new Space(x.getEContainingClass());
            final PredictionPipeline pipeline;
            try(final MockedStatic<BeanFactory> components = steps.components()) {
                pipeline = PredictionPipeline.of(definition, space, new Constant(List.of(1.0, 2.0)));
            }
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, 0.0);
            final TypedEObject result = output.newEObject();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.predict(candidate, result));

            // then
            final String message = e.getMessage();
            Assertions.assertTrue(message.contains("The input 'x:0' of the model 'de.evoal.test.ml.constant' is "
                                                   + "-Infinity"), message);
            Assertions.assertTrue(message.endsWith("This may be a result of the data preparation."), message);
        }

        @Test
        public void anInputOfAMultiModelNamesTheMultiModel() {
            // given
            final ModelFunction part = new Constant(List.of(1.0, 2.0));
            final ModelFunction multiModel = new MultiModelFunction(input, output, List.of(part));
            final ModelPredictionComponent step = step(multiModel);
            final TypedEObject row = row();
            row.eSet(x, Double.NaN);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> step.apply(row));

            // then
            final String message = e.getMessage();
            Assertions.assertTrue(message.contains("The input 'x:0' of the model "
                                                   + "'de.evoal.surrogate.ml.multi-model' is NaN"), message);
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void theImplicitPipelineOfAForeignModelNamesTheModelTheInputAndTheValue(final double value) {
            // given: a foreign ONNX model has no stored pipeline and so no 'model-prediction' step
            final ModelFunction foreign = new ModelFunction(ONNXModelStorage.FOREIGN_MODEL, input, output) {
                @Override
                public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
                    out.eSet(y0, in.eGetAsDouble(x));
                    out.eSet(y1, in.eGetAsDouble(x));
                }
            };
            final PredictionPipeline pipeline = PredictionPipeline.implicit(foreign);
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, value);
            final TypedEObject result = output.newEObject();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.predict(candidate, result));

            // then
            Assertions.assertEquals("The input 'x:0' of the model '" + ONNXModelStorage.FOREIGN_MODEL + "' is "
                                    + value + ", but the model needs a finite number. This may be a result of the "
                                    + "data preparation.", e.getMessage());
            Assertions.assertFalse(result.eIsSet(y0));
        }

        @Test
        public void thePreparationOfAStoredPipelineStopsOnALogarithmOfZero() {
            // given: the step turns the input 0 into -Infinity
            final ConcreteStep logarithm = steps.preparation(PipelineSteps.TEST_LOGARITHM, List.of(x), Map.of());
            final PipelineDefinition definition = PipelineSteps.pipeline("predicting", logarithm,
                                                                         steps.prediction());
            final Space space = new Space(x.getEContainingClass());
            final PredictionPipeline pipeline;
            try(final MockedStatic<BeanFactory> components = steps.components()) {
                pipeline = PredictionPipeline.of(definition, space, new Constant(List.of(1.0, 2.0)));
            }
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, 0.0);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.prepare(candidate));

            // then
            Assertions.assertEquals("The input 'x:0' of the model 'de.evoal.test.ml.constant' is -Infinity, but the "
                                    + "model needs a finite number. This may be a result of the data preparation.",
                                    e.getMessage());
        }

        @Test
        public void thePreparationOfTheImplicitPipelineNamesTheModelTheInputAndTheValue() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(new Constant(List.of(1.0, 2.0)));
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, Double.NaN);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> pipeline.prepare(candidate));

            // then
            Assertions.assertEquals("The input 'x:0' of the model 'de.evoal.test.ml.constant' is NaN, but the model "
                                    + "needs a finite number. This may be a result of the data preparation.",
                                    e.getMessage());
        }

        @Test
        public void finiteInputsArePrepared() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(new Constant(List.of(1.0, 2.0)));
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, Double.MAX_VALUE);

            // when
            final TypedEObject prepared = pipeline.prepare(candidate);

            // then
            Assertions.assertEquals(Double.MAX_VALUE, prepared.eGetAsDouble(x));
        }

        @Test
        public void finiteInputsArePredicted() {
            // given
            final ModelPredictionComponent step = step(new Constant(List.of(1.0, 2.0)));
            final TypedEObject row = row();
            row.eSet(x, -Double.MAX_VALUE);

            // when
            step.apply(row);

            // then
            Assertions.assertEquals(1.0, row.eGetAsDouble(y0));
        }
    }

    /**
     * @return A {@code 'model-prediction'} step whose pipeline context holds the model.
     */
    private static ModelPredictionComponent step(final ModelFunction model) {
        final InterpreterState context = new InterpreterState();
        final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
        variable.setName("model-function");
        context.put(variable, new ModelFunctionData(model, Optional.empty(), Optional.empty()));
        final ModelPredictionComponent step = new ModelPredictionComponent();
        step.setContext(context);

        return step;
    }

    /**
     * @return A pipeline row with the input x:0 = 1.0 and no outputs.
     */
    private TypedEObject row() {
        final TypedEObject row = new TypedEObject(new Space(x.getEContainingClass()));
        row.eSet(x, 1.0);

        return row;
    }
}
