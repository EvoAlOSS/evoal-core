package de.evoal.surrogate.main.pipeline;

import java.lang.reflect.Field;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The steps {@code 'training-data-loader'} and {@code 'test-data-loader'} read data files, which cannot
 *   hold structured data.
 */
public class DataLoaderTest {
    private final EObject configuration = EcoreFactory.eINSTANCE.createEObject();

    private final EReference model = EcoreFactory.eINSTANCE.createEReference();

    private final EAttribute x = EcoreFactory.eINSTANCE.createEAttribute();

    /**
     * Gives the loader a file, the input feature x and the output features.
     */
    private void configure(final PipelineComponentImpl loader, final List<EStructuralFeature> outputs)
            throws ReflectiveOperationException {
        x.setName("x");
        x.setEType(EcorePackage.Literals.EDOUBLE);
        model.setName("f");
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.getEStructuralFeatures()
            .addAll(List.of(x, model));
        final Space space = new Space(type);
        loader.setFeatures(space, space, space);

        final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
        Mockito.when(evaluator.attributeToJava(ArgumentMatchers.any(), ArgumentMatchers.anyString(),
                                               ArgumentMatchers.any()))
               .thenReturn(List.of("data.csv"));
        inject(loader, "evaluator", evaluator);

        final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
        Mockito.when(attributes.lookup(configuration, "input-features"))
               .thenReturn(List.of(x));
        Mockito.when(attributes.lookup(configuration, "output-features"))
               .thenReturn(outputs);
        inject(loader, "attributes", attributes);
    }

    private static void inject(final PipelineComponentImpl loader, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = loader.getClass()
                                  .getDeclaredField(name);
        field.setAccessible(true);
        field.set(loader, value);
    }

    static Stream<Arguments> loaders() {
        return Stream.of(Arguments.of("training-data-loader", new TrainingDataLoaderComponent()),
                         Arguments.of("test-data-loader", new TestDataLoaderComponent()));
    }

    @Nested
    @DisplayName("given structured data among the features")
    class GivenStructuredData {
        @ParameterizedTest(name = "{0}")
        @MethodSource("de.evoal.surrogate.main.pipeline.DataLoaderTest#loaders")
        public void theLoaderIsRejected(final String name, final PipelineComponentImpl loader)
                throws ReflectiveOperationException {
            // given
            configure(loader, List.of(model));

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> loader.init(configuration));

            // then
            Assertions.assertEquals("'" + name + "' cannot read the structured data [f], since a data file cannot hold "
                                    + "models. Remove it from the input and output features.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given only numbers")
    class GivenNumbers {
        @ParameterizedTest(name = "{0}")
        @MethodSource("de.evoal.surrogate.main.pipeline.DataLoaderTest#loaders")
        public void theLoaderIsAccepted(final String name, final PipelineComponentImpl loader)
                throws ReflectiveOperationException {
            // given
            configure(loader, List.of());

            // when, then
            Assertions.assertDoesNotThrow(() -> loader.init(configuration), name);
        }
    }
}
