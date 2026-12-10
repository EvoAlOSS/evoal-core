package de.evoal.surrogate.main.pipeline;

import java.lang.reflect.Field;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.CorePackage;

/**
 * The pipeline step {@code 'model-learner'} ({@link ModelLearnerComponent}) needs its
 *   {@code 'model'} and its {@code 'model-file'}. Both are optional in the DL, since an MLL file
 *   derives them, so a configuration that leaves them out is rejected with the attribute.
 */
public class ModelLearnerComponentTest {
    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private final ModelLearnerComponent learner = new ModelLearnerComponent();

    private DefinitionModule pipeline;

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

        final Field helperField = ModelLearnerComponent.class.getDeclaredField("helper");
        helperField.setAccessible(true);
        helperField.set(learner, helper);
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
