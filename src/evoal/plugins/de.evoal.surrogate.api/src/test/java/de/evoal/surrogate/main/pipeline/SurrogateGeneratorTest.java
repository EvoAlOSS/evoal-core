package de.evoal.surrogate.main.pipeline;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.api.cdi.SurrogateProducer;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.ModelStorageFactory;

/**
 * The generator step {@code 'trained-model'} loads its model with its reads and writes, in the
 *   order of the model file, as the surrogate of a search does.
 */
public class SurrogateGeneratorTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();

    @TempDir
    Path folder;

    private File file;
    private Space pipeline;
    private ModelStorageFactory storages;
    private ModelFunctionFactory factory;

    /**
     * The model y = a − 2b of its first input a and second input b, in the order of its input
     *   space, as SVR, kNN and GP read their inputs.
     */
    private static ModelFunction model(final Space input, final Space output) {
        return new ModelFunction("de.evoal.test.ml.difference", input, output) {
            @Override
            public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
                final List<EStructuralFeature> inputs = List.copyOf(input);
                final EStructuralFeature target = output.iterator().next();
                final double a = in.eGetAsDouble(inputs.get(0));
                final double b = in.eGetAsDouble(inputs.get(1));

                out.eSet(target, a - 2.0 * b);
            }
        };
    }

    @BeforeEach
    void setUp() throws IOException {
        file = Files.writeString(folder.resolve("model.pson"), "{}").toFile();
        pipeline = new Space(eClass("row", "x:0", "x:1", "y:0"));

        storages = Mockito.mock(ModelStorageFactory.class);
        factory = Mockito.mock(ModelFunctionFactory.class);
        Mockito.when(factory.load(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
               .thenAnswer(call -> new ModelFunctionData(model(call.getArgument(1), call.getArgument(2)),
                                                         Optional.empty(), Optional.empty()));
        final FeatureNames stored = new FeatureNames(List.of("x:0", "x:1"), List.of("y:0"));
        Mockito.when(storages.featureNames(ArgumentMatchers.any())).thenReturn(Optional.of(stored));
    }

    private static EClass eClass(final String name, final String... features) {
        final EClass result = EcoreFactory.eINSTANCE.createEClass();
        result.setName(name + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(result);
        for(final String feature : features) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(feature);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            attribute.setUnsettable(true);
            result.getEStructuralFeatures().add(attribute);
        }

        return result;
    }

    /**
     * @return The step, initialised with the reads and writes.
     */
    private SurrogateGenerator step(final List<String> reads, final List<String> writes) throws Exception {
        final EObject configuration = EcoreFactory.eINSTANCE.createEObject();
        final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
        Mockito.when(attributes.lookup(configuration, "model-file")).thenReturn(file.getPath());

        final SurrogateProducer producer = new SurrogateProducer();
        inject(producer, "factory", factory);
        inject(producer, "storages", storages);

        final SurrogateGenerator step = new SurrogateGenerator();
        inject(step, "attribute", attributes);
        inject(step, "producer", producer);
        final Space readSpace = subSpace(reads);
        final Space writeSpace = subSpace(writes);
        step.setFeatures(pipeline, readSpace, writeSpace);
        step.init(configuration);

        return step;
    }

    private Space subSpace(final List<String> names) {
        final List<EStructuralFeature> features = names.stream()
                                                       .map(name -> pipeline.find(name).orElseThrow())
                                                       .toList();

        return pipeline.subSpace(features);
    }

    private static void inject(final Object target, final String field, final Object value)
            throws ReflectiveOperationException {
        final Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

    private double predict(final SurrogateGenerator step) {
        final TypedEObject row = pipeline.newEObject();
        final EStructuralFeature x0 = pipeline.find("x:0").orElseThrow();
        final EStructuralFeature x1 = pipeline.find("x:1").orElseThrow();
        final EStructuralFeature y0 = pipeline.find("y:0").orElseThrow();
        row.eSet(x0, 5.0);
        row.eSet(x1, 1.0);

        final TypedEObject result = step.apply(row);

        return result.eGetAsDouble(y0);
    }

    @Nested
    @DisplayName("given a model of x:0 and x:1 that predicts y:0")
    class ModelOfTwoInputs {
        @Test
        public void readsInTheOrderOfTheModelFilePredictTheModel() throws Exception {
            // given
            final SurrogateGenerator step = step(List.of("x:0", "x:1"), List.of("y:0"));

            // when
            final double prediction = predict(step);

            // then
            Assertions.assertEquals(3.0, prediction);
        }

        @Test
        public void readsInAnotherOrderPredictTheSame() throws Exception {
            // given
            final SurrogateGenerator step = step(List.of("x:1", "x:0"), List.of("y:0"));

            // when
            final double prediction = predict(step);

            // then
            Assertions.assertEquals(3.0, prediction);
        }

        @Test
        public void aMissingReadIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> step(List.of("x:0"), List.of("y:0")));

            // then
            Assertions.assertTrue(e.getMessage().contains("'reads' [x:0]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("'trained-model' step"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("missing [x:1]"), e.getMessage());
        }

        @Test
        public void anotherWriteThanTheModelsIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> step(List.of("x:0", "x:1"), List.of("x:0")));

            // then
            Assertions.assertTrue(e.getMessage().contains("'writes' [x:0]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("missing [y:0]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("not in the model [x:0]"), e.getMessage());
        }
    }
}
