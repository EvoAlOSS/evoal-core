package de.evoal.surrogate.main.pipeline;

import java.io.File;
import java.lang.reflect.Field;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

import de.evoal.surrogate.api.function.FittedParameters;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.function.PipelineSteps;
import de.evoal.surrogate.api.training.ModelLearner;
import de.evoal.surrogate.main.training.ModelLearnerFactory;

/**
 * The pipeline step {@code 'model-learner'} ({@link ModelLearnerComponent}) needs its
 *   {@code 'model'} and its {@code 'model-file'}. Both are optional in the DL, since an MLL file
 *   derives them, so a configuration that leaves them out is rejected with the attribute. It learns no
 *   model if predicting runs a preparation step that learning did not run.
 */
public class ModelLearnerComponentTest {
    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private final ModelLearnerComponent learner = new ModelLearnerComponent();

    private DefinitionModule pipeline;

    /**
     * Sets a field that CDI sets in a run.
     */
    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = ModelLearnerComponent.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(learner, value);
    }

    /**
     * @return The type of the module with the given name.
     */
    private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
        return module.getTypes()
                     .stream()
                     .filter(definition -> name.equals(definition.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    /**
     * @return A configuration of {@code 'model-learner'} without attributes.
     */
    private EObject modelLearner() {
        final ClassDefinition type = typeOf(pipeline, "model-learner");
        final EClass eClass = dynamicClasses.toEClass(type);

        return EcoreUtil.create(eClass);
    }

    /**
     * @return A configuration of {@code 'multi-model'}, a concrete model type of the module of
     *   {@code 'surrogate'}, the type of {@code 'model'}.
     */
    private EObject multiModel() {
        final ClassDefinition learnerType = typeOf(pipeline, "model-learner");
        final EClass learnerClass = dynamicClasses.toEClass(learnerType);
        final EStructuralFeature model = learnerClass.getEStructuralFeature("model");
        final EClass surrogateClass = (EClass) model.getEType();
        final ClassDefinition surrogate = DynamicEClassProvider.toClassDefinition(surrogateClass)
                                                               .orElseThrow();
        final DefinitionModule ml = (DefinitionModule) surrogate.eContainer();
        final ClassDefinition multiModelType = typeOf(ml, "multi-model");
        final EClass multiModelClass = dynamicClasses.toEClass(multiModelType);

        return EcoreUtil.create(multiModelClass);
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        dynamicClasses.registerPackage(CorePackage.eINSTANCE);
        pipeline = LanguageHelper.loadFromClasspath("de/evoal/surrogate/pipeline.dl");

        final AttributeHelper helper = new AttributeHelper();
        final Field evaluatorField = AttributeHelper.class.getDeclaredField("evaluator");
        evaluatorField.setAccessible(true);
        evaluatorField.set(helper, new AttributeEvaluator());

        inject("helper", helper);
    }

    @Nested
    @DisplayName("given a predicting use case with a preparation step")
    class PreparationStepOfPredicting {
        private EObject configuration;

        private final InterpreterState context = new InterpreterState();

        private final ModelFunctionFactory functions = Mockito.mock(ModelFunctionFactory.class);

        private final ModelLearner modelLearner = Mockito.mock(ModelLearner.class);

        private ConcreteStep normalisation;

        /**
         * Configures the learner of y:0 from x:0. Predicting normalises x:0.
         */
        @BeforeEach
        public void configure() throws Exception {
            final EAttribute x = attribute("x:0");
            final EAttribute y = attribute("y:0");
            final EClass row = EcoreFactory.eINSTANCE.createEClass();
            row.setName("row");
            row.getEStructuralFeatures()
               .addAll(List.of(x, y));
            final EPackage rows = EcoreFactory.eINSTANCE.createEPackage();
            rows.getEClassifiers()
                .add(row);
            final Space space = new Space(row);
            final Space input = space.subSpace(List.of(x));
            final Space output = space.subSpace(List.of(y));

            final PipelineSteps steps = new PipelineSteps();
            normalisation = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), Map.of());
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", normalisation,
                                                                         steps.prediction());
            final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
            variable.setName("predicting");
            context.put(variable, predicting);

            final ModelFunction function = Mockito.mock(ModelFunction.class);
            Mockito.when(function.getInput())
                   .thenReturn(input);
            Mockito.when(function.getOutput())
                   .thenReturn(output);
            Mockito.when(modelLearner.toFunction())
                   .thenReturn(function);
            final ModelLearnerFactory learners = Mockito.mock(ModelLearnerFactory.class);
            Mockito.when(learners.create(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenReturn(modelLearner);
            inject("factory", learners);
            Mockito.when(functions.create(ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenReturn(new ModelFunctionData(function, Optional.empty(), Optional.empty()));
            inject("functionFactory", functions);

            configuration = modelLearner();
            final EObject model = multiModel();
            set(configuration, "model", model);
            set(configuration, "model-file", "model.pson");
            set(configuration, "input-features", List.of(x));
            set(configuration, "output-features", List.of(y));
            learner.setFeatures(space, space, space);
            learner.init(configuration);
            learner.setContext(context);
        }

        private static EAttribute attribute(final String name) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);

            return attribute;
        }

        private static void set(final EObject configuration, final String name, final Object value) {
            final EStructuralFeature feature = configuration.eClass()
                                                            .getEStructuralFeature(name);
            configuration.eSet(feature, value);
        }

        @Test
        public void noModelIsLearnedIfLearningDidNotRunTheStep() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, learner::close);

            // then
            final String message = e.getMessage();
            Assertions.assertTrue(message.contains("'min-max-normalisation' of [x:0] (minimum, maximum). "
                                                   + "Learning did not run them."), message);
            Mockito.verify(modelLearner, Mockito.never())
                   .learn();
        }

        @ParameterizedTest
        @ValueSource(strings = {"my model.pson", "model #1?.pson", "100%25/Model.PSON", "out.put/model.v2.pson"})
        public void theModelFileHasTheStatedName(final String name) throws InitializationException {
            // given
            final Map<String, List<Double>> parameters = Map.of("minimum", List.of(0.0), "maximum", List.of(10.0));
            FittedParameters.of(context)
                            .record(normalisation.getConfiguration(), parameters);
            set(configuration, "model-file", name);
            learner.init(configuration);

            // when
            try(final MockedStatic<BeanFactory> components = new PipelineSteps().components()) {
                learner.close();
            }

            // then
            final ArgumentCaptor<URI> location = ArgumentCaptor.forClass(URI.class);
            Mockito.verify(functions)
                   .create(location.capture(), ArgumentMatchers.any());
            final String path = location.getValue()
                                        .getPath();
            Assertions.assertEquals(new File(name).getAbsoluteFile(), new File(path));
            Mockito.verify(functions, Mockito.atLeastOnce())
                   .requireWriter(ArgumentMatchers.any(), ArgumentMatchers.eq("pson"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"model", "out.put/model"})
        public void aModelFileWithoutAnExtensionIsRejectedBeforeTheTraining(final String name) {
            // given
            set(configuration, "model-file", name);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> learner.init(configuration));

            // then
            final String path = new File(name).getAbsolutePath();
            Assertions.assertEquals("The name of the model file '" + path + "' has no extension that names its "
                                    + "format. Add one, e.g. '.pson' or '.onnx'.", e.getMessage());
        }

        @Test
        public void theModelIsLearnedIfLearningFittedTheStep() {
            // given
            final Map<String, List<Double>> parameters = Map.of("minimum", List.of(0.0), "maximum", List.of(10.0));
            FittedParameters.of(context)
                            .record(normalisation.getConfiguration(), parameters);

            // when
            try(final MockedStatic<BeanFactory> components = new PipelineSteps().components()) {
                learner.close();
            }

            // then
            Mockito.verify(modelLearner)
                   .learn();
            final ModelFunctionData model = (ModelFunctionData) context.getByName("model-function");
            Assertions.assertTrue(model.pipeline().definition().isPresent());
        }
    }

    @Nested
    @DisplayName("given rows whose outputs passed preparation steps")
    class PreparedOutputs {
        private final InterpreterState context = new InterpreterState();

        private final PipelineSteps steps = new PipelineSteps();

        private EAttribute x;

        private EAttribute y;

        private Space space;

        /**
         * Configures the learner of y:0 from x:0. Predicting runs the step on y:0, so the prediction
         *   pipeline undoes it after the prediction.
         */
        private void configure(final ConcreteStep stepOfOutput) throws Exception {
            final PipelineDefinition predicting = PipelineSteps.pipeline("predicting", stepOfOutput,
                    steps.prediction());
            final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
            variable.setName("predicting");
            context.put(variable, predicting);

            final ModelFunction function = Mockito.mock(ModelFunction.class);
            Mockito.when(function.getInput())
                   .thenReturn(space.subSpace(List.of(x)));
            Mockito.when(function.getOutput())
                   .thenReturn(space.subSpace(List.of(y)));
            final ModelLearner modelLearner = Mockito.mock(ModelLearner.class);
            Mockito.when(modelLearner.toFunction())
                   .thenReturn(function);
            final ModelLearnerFactory learners = Mockito.mock(ModelLearnerFactory.class);
            Mockito.when(learners.create(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenReturn(modelLearner);
            inject("factory", learners);
            final ModelFunctionFactory functions = Mockito.mock(ModelFunctionFactory.class);
            Mockito.when(functions.create(ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenReturn(new ModelFunctionData(function, Optional.empty(), Optional.empty()));
            inject("functionFactory", functions);

            final EObject configuration = modelLearner();
            PreparationStepOfPredicting.set(configuration, "model", multiModel());
            PreparationStepOfPredicting.set(configuration, "model-file", "model.pson");
            PreparationStepOfPredicting.set(configuration, "input-features", List.of(x));
            PreparationStepOfPredicting.set(configuration, "output-features", List.of(y));
            learner.setFeatures(space, space, space);
            learner.init(configuration);
            learner.setContext(context);
        }

        @BeforeEach
        public void createSpace() {
            x = PreparationStepOfPredicting.attribute("x:0");
            y = PreparationStepOfPredicting.attribute("y:0");
            final EClass row = EcoreFactory.eINSTANCE.createEClass();
            row.setName("row");
            row.getEStructuralFeatures()
               .addAll(List.of(x, y));
            final EPackage rows = EcoreFactory.eINSTANCE.createEPackage();
            rows.getEClassifiers()
                .add(row);
            space = new Space(row);
        }

        /**
         * Learns from rows with the given values of y:0, as the preparation steps left them.
         *
         * @return The mean of y:0 that the model keeps.
         */
        private double trainingMeanOf(final double... preparedValues) {
            for(final double value : preparedValues) {
                final TypedEObject row = space.newEObject();
                row.eSet(x, 1.0);
                row.eSet(y, value);
                learner.apply(row);
            }

            try(final MockedStatic<BeanFactory> components = steps.components()) {
                learner.close();
            }

            final ModelFunctionData model = (ModelFunctionData) context.getByName("model-function");

            return model.trainingMeans().get(y);
        }

        @Test
        public void theMeanIsInTheOriginalUnitOfALinearStep() throws Exception {
            // given: z = (y - 10) / 2
            configure(steps.preparation(PipelineSteps.Z_SCORE, List.of(y),
                                        Map.of("μ", List.of(10.0), "σ", List.of(2.0))));

            // when: y = 8, 10 and 18
            final double mean = trainingMeanOf(-1.0, 0.0, 4.0);

            // then
            Assertions.assertEquals(12.0, mean, 1e-12);
        }

        @Test
        public void everyValueIsRestoredBeforeTheMeanOfANonLinearStep() throws Exception {
            // given
            configure(steps.preparation(PipelineSteps.TEST_LOGARITHM, List.of(y), Map.of()));

            // when: y = 1 and e², the mean of the logarithms would give e
            final double mean = trainingMeanOf(0.0, 2.0);

            // then
            Assertions.assertEquals((1.0 + Math.exp(2.0)) / 2.0, mean, 1e-12);
        }

        @Test
        public void withoutStepsTheMeanIsThatOfTheValues() throws Exception {
            // given
            configure(steps.preparation(PipelineSteps.TEST_PREPARATION, List.of(x), Map.of()));

            // when
            final double mean = trainingMeanOf(1.0, 2.0, 6.0);

            // then
            Assertions.assertEquals(3.0, mean, 1e-15);
        }
    }

    @Nested
    @DisplayName("given a training row with a value that is not a finite number")
    class NonFiniteTrainingValue {
        private final ModelLearner modelLearner = Mockito.mock(ModelLearner.class);

        private EAttribute x;

        private EAttribute y;

        private Space space;

        /**
         * Configures the learner of y:0 from x:0.
         */
        @BeforeEach
        public void configure() throws Exception {
            x = PreparationStepOfPredicting.attribute("x:0");
            y = PreparationStepOfPredicting.attribute("y:0");
            final EClass row = EcoreFactory.eINSTANCE.createEClass();
            row.setName("row");
            row.getEStructuralFeatures()
               .addAll(List.of(x, y));
            final EPackage rows = EcoreFactory.eINSTANCE.createEPackage();
            rows.getEClassifiers()
                .add(row);
            space = new Space(row);

            final ModelLearnerFactory learners = Mockito.mock(ModelLearnerFactory.class);
            Mockito.when(learners.create(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenReturn(modelLearner);
            inject("factory", learners);
            inject("functionFactory", Mockito.mock(ModelFunctionFactory.class));

            final EObject configuration = modelLearner();
            PreparationStepOfPredicting.set(configuration, "model", multiModel());
            PreparationStepOfPredicting.set(configuration, "model-file", "model.pson");
            PreparationStepOfPredicting.set(configuration, "input-features", List.of(x));
            PreparationStepOfPredicting.set(configuration, "output-features", List.of(y));
            learner.setFeatures(space, space, space);
            learner.init(configuration);
        }

        private TypedEObject row(final double xValue, final double yValue) {
            final TypedEObject row = space.newEObject();
            row.eSet(x, xValue);
            row.eSet(y, yValue);

            return row;
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void anInputStopsTheTrainingNamingTheModelTheFeatureAndTheValue(final double value) {
            // given
            final TypedEObject row = row(value, 1.0);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> learner.apply(row));

            // then
            Assertions.assertEquals("The input 'x:0' of a training row of the model "
                                    + "'de.evoal.surrogate.ml.multi-model' is " + value + ", but the model needs a "
                                    + "finite number. This may be a result of the data preparation.", e.getMessage());
            Mockito.verify(modelLearner, Mockito.never())
                   .add(ArgumentMatchers.any());
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        public void anOutputStopsTheTrainingNamingTheModelTheFeatureAndTheValue(final double value) {
            // given
            final TypedEObject row = row(1.0, value);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> learner.apply(row));

            // then
            Assertions.assertEquals("The output 'y:0' of a training row of the model "
                                    + "'de.evoal.surrogate.ml.multi-model' is " + value + ", but the model needs a "
                                    + "finite number. This may be a result of the data preparation.", e.getMessage());
            Mockito.verify(modelLearner, Mockito.never())
                   .add(ArgumentMatchers.any());
        }

        @Test
        public void finiteValuesReachTheLearner() {
            // given
            final TypedEObject row = row(-Double.MAX_VALUE, Double.MIN_VALUE);

            // when
            learner.apply(row);

            // then
            Mockito.verify(modelLearner)
                   .add(row);
        }

        @Test
        public void aRowWithoutAValueReachesTheLearner() {
            // given: the learner leaves an incomplete row out
            final TypedEObject row = space.newEObject();
            row.eSet(y, 1.0);

            // when
            learner.apply(row);

            // then
            Mockito.verify(modelLearner)
                   .add(row);
        }

        @Test
        public void aNaNInARowWithoutAnOutputStopsTheTraining() {
            // given: the learner would leave the incomplete row out
            final TypedEObject row = space.newEObject();
            row.eSet(x, Double.NaN);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> learner.apply(row));

            // then
            Assertions.assertEquals("The input 'x:0' of a training row of the model "
                                    + "'de.evoal.surrogate.ml.multi-model' is NaN, but the model needs a finite "
                                    + "number. This may be a result of the data preparation.", e.getMessage());
            Mockito.verify(modelLearner, Mockito.never())
                   .add(ArgumentMatchers.any());
        }
    }

    @Nested
    @DisplayName("given a configuration without a model")
    class WithoutModel {
        @Test
        public void theLearnerIsRejectedWithTheModel() {
            // given
            final EObject configuration = modelLearner();

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> learner.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("No value for attribute 'model' of 'model-learner'. "
                                    + "Please check your configuration.", message);
        }
    }

    @Nested
    @DisplayName("given a configuration with a model, but without a model file")
    class WithoutModelFile {
        @Test
        public void theLearnerIsRejectedWithTheModelFile() {
            // given
            final EObject configuration = modelLearner();
            final EStructuralFeature model = configuration.eClass()
                                                          .getEStructuralFeature("model");
            final EObject multiModel = multiModel();
            configuration.eSet(model, multiModel);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> learner.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("No value for attribute 'model-file' of 'model-learner'. "
                                    + "Please check your configuration.", message);
        }
    }
}
