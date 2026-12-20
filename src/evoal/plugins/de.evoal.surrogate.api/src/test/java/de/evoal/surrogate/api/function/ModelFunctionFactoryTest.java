package de.evoal.surrogate.api.function;

import java.io.File;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.api.io.pson.SurrogateConfigurations;

/**
 * The check that a model type can be stored in the format of the model file (#348), and the check of the
 *   prediction pipeline when a model file is loaded.
 */
public class ModelFunctionFactoryTest {
    private static final String MODEL = "de.evoal.surrogate.smile.ml.gaussian-process";

    @Test
    public void aFormatOfTheModelTypeIsAccepted() {
        Assertions.assertDoesNotThrow(() -> ModelFunctionFactory.requireFormat(MODEL, "pson", List.of("pson")));
    }

    @Test
    public void anotherFormatIsRejectedWithTheFormatsOfTheModelType() {
        final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                () -> ModelFunctionFactory.requireFormat(MODEL, "onnx", List.of("pson")));

        Assertions.assertEquals("The model type 'de.evoal.surrogate.smile.ml.gaussian-process' cannot be stored as "
                                + "'.onnx'. It supports: pson.",
                                e.getMessage());
    }

    @Test
    public void aModelTypeWithoutWriterSupportsNoFormat() {
        final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                () -> ModelFunctionFactory.requireFormat(MODEL, "pson", List.of()));

        Assertions.assertTrue(e.getMessage().endsWith("It supports: no format."), e.getMessage());
    }

    @Nested
    @DisplayName("given a model file with a preparation step")
    class ModelFileWithPreparation {
        private final PipelineSteps steps = new PipelineSteps();

        private final ModelFunctionFactory factory = Mockito.spy(new ModelFunctionFactory());

        private File file;

        private Space input;

        private Space output;

        private EAttribute x;

        private EAttribute y;

        private static EAttribute attribute(final String name) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            attribute.setUnsettable(true);

            return attribute;
        }

        /**
         * Reads PSON files of the model y:0 = x:0 + 1 without CDI.
         */
        @BeforeEach
        public void setUp(final @TempDir Path folder) throws ReflectiveOperationException {
            x = attribute("x:0");
            y = attribute("y:0");
            final EClass row = EcoreFactory.eINSTANCE.createEClass();
            row.setName("row");
            row.getEStructuralFeatures()
               .addAll(List.of(x, y));
            final EPackage rows = EcoreFactory.eINSTANCE.createEPackage();
            rows.getEClassifiers()
                .add(row);
            final Space space = new Space(row);
            input = space.subSpace(List.of(x));
            output = space.subSpace(List.of(y));
            file = folder.resolve("model.pson")
                         .toFile();

            final ModelStorageFactory storages = Mockito.mock(ModelStorageFactory.class);
            Mockito.when(storages.create(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                   .thenAnswer(invocation -> {
                       final PSONModelStorage storage = new PSONModelStorage();
                       steps.inject(storage);
                       final URI location = invocation.getArgument(0);

                       return storage.setLocation(location)
                                     .setSpaces(input, output);
                   });
            final Field field = ModelFunctionFactory.class.getDeclaredField("factory");
            field.setAccessible(true);
            field.set(factory, storages);
            Mockito.doReturn(List.of())
                   .when(factory)
                   .writableFormats(ArgumentMatchers.any());
        }

        /**
         * Writes and loads a model file whose pipeline normalises x:0 with the parameters.
         */
        private ModelFunctionData load(final Map<String, List<Double>> parameters) throws Exception {
            final List<EStructuralFeature> features = List.of(x);
            final PipelineDefinition pipeline = PipelineSteps.pipeline("predicting",
                    steps.preparation(PipelineSteps.MIN_MAX, features, parameters), steps.prediction());
            final SurrogateConfiguration configuration = new SurrogateConfiguration();
            configuration.setName(MODEL);
            configuration.setInputData(input);
            configuration.setOutputData(output);
            configuration.setPredictionPipeline(pipeline);
            final String text = SurrogateConfigurations.writer()
                                                       .writeValueAsString(configuration);
            Files.writeString(file.toPath(), text);

            try(final MockedStatic<BeanFactory> beans = steps.components()) {
                final ModelReader<?, ?> reader = Mockito.mock(ModelReader.class);
                Mockito.doReturn(new PlusOne())
                       .when(reader)
                       .load();
                beans.when(() -> BeanFactory.create(MODEL + "-reader-pson", ModelReader.class))
                     .thenReturn(reader);

                return factory.load(file.toURI(), input, output);
            }
        }

        @Test
        public void theModelPredictsWithTheStoredParameters() throws Exception {
            // given
            final ModelFunctionData model = load(Map.of("minimum", List.of(0.0), "maximum", List.of(10.0)));
            final TypedEObject candidate = input.newEObject();
            candidate.eSet(x, 5.0);
            final TypedEObject result = output.newEObject();

            // when
            model.predict(candidate, result);

            // then
            Assertions.assertEquals(1.5, result.eGetAsDouble(y), 1e-12);
        }

        @Test
        public void aStepWithoutParametersIsAnErrorWithTheFile() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> load(Map.of()));

            // then
            final String expected = "Cannot use the model file '" + file + "'. The prediction pipeline has preparation "
                                    + "steps without parameters: 'min-max-normalisation' of [x:0] (minimum, maximum). "
                                    + "The model would fit them on the first predicted row. Train it again.";
            Assertions.assertEquals(expected, e.getMessage());
        }

        /**
         * The model y:0 = x:0 + 1.
         */
        private final class PlusOne extends ModelFunction {
            PlusOne() {
                super(MODEL, ModelFileWithPreparation.this.input, ModelFileWithPreparation.this.output);
            }

            @Override
            public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
                out.eSet(y, in.eGetAsDouble(x) + 1.0);
            }
        }
    }
}
