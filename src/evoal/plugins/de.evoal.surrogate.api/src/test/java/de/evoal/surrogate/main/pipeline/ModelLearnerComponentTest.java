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
