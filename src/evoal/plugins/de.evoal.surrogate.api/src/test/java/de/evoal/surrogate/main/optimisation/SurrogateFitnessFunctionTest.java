package de.evoal.surrogate.main.optimisation;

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
 * The surrogate loads its model with the configured features, in the order of the model file,
 *   and writes only the model's outputs into the optimisation space.
 */
public class SurrogateFitnessFunctionTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();

    @TempDir
    Path folder;

    private File file;
    private Space searchSpace;
    private Space optimisationSpace;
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
        searchSpace = new Space(eClass("search", "x:0", "x:1", "x:2"));
        optimisationSpace = new Space(eClass("optimisation", "y:0", "y:1"));

        storages = Mockito.mock(ModelStorageFactory.class);
        factory = Mockito.mock(ModelFunctionFactory.class);
        Mockito.when(factory.load(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
               .thenAnswer(call -> new ModelFunctionData(model(call.getArgument(1), call.getArgument(2)),
                                                         Optional.empty(), Optional.empty()));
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
     * The model file stores the given features.
     */
    private void stores(final List<String> inputs, final List<String> outputs) {
        final FeatureNames stored = new FeatureNames(inputs, outputs);
        Mockito.when(storages.featureNames(ArgumentMatchers.any())).thenReturn(Optional.of(stored));
    }

    /**
     * @return The surrogate, initialised with the configured features.
     */
    private SurrogateFitnessFunction surrogate(final List<String> inputs, final List<String> outputs)
            throws ReflectiveOperationException {
        final EObject configuration = EcoreFactory.eINSTANCE.createEObject();
        final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
        Mockito.when(attributes.lookup(configuration, "model-file")).thenReturn(file.getPath());
        final List<EStructuralFeature> inputSpace = features(searchSpace, optimisationSpace, inputs);
        final List<EStructuralFeature> outputSpace = features(optimisationSpace, searchSpace, outputs);
        Mockito.when(attributes.lookup(configuration, "input-space")).thenReturn(inputSpace);
        Mockito.when(attributes.lookup(configuration, "output-space")).thenReturn(outputSpace);

        final SurrogateFitnessFunction surrogate = new SurrogateFitnessFunction();
        inject(surrogate, "attribute", attributes);
        inject(surrogate, "searchSpace", searchSpace);
        inject(surrogate, "optimisationSpace", optimisationSpace);
        inject(surrogate, "producer", producer());
        surrogate.init(configuration);

        return surrogate;
    }

    private SurrogateProducer producer() throws ReflectiveOperationException {
        final SurrogateProducer producer = new SurrogateProducer();
        inject(producer, "factory", factory);
        inject(producer, "storages", storages);

        return producer;
    }

    /**
     * @return The features of the names, from the first space that has them.
     */
    private static List<EStructuralFeature> features(final Space space, final Space other, final List<String> names) {
        return names.stream()
                    .map(name -> space.find(name).or(() -> other.find(name)).orElseThrow())
                    .toList();
    }

    private static void inject(final Object target, final String field, final Object value)
            throws ReflectiveOperationException {
        final Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

    private static List<String> inputNamesOf(final SurrogateFitnessFunction surrogate) {
        return surrogate.getModelFunctionData()
                        .function()
                        .getInput()
                        .stream()
                        .map(EStructuralFeature::getName)
                        .toList();
    }

    private TypedEObject candidate(final double x0, final double x1) {
        final TypedEObject candidate = searchSpace.newEObject();
        candidate.eSet(searchSpace.find("x:0").orElseThrow(), x0);
        candidate.eSet(searchSpace.find("x:1").orElseThrow(), x1);
        candidate.eSet(searchSpace.find("x:2").orElseThrow(), 100.0);

        return candidate;
    }

    @Nested
    @DisplayName("given a model of x:0 and x:1 that predicts the second optimisation feature")
    class SecondOutput {
        @BeforeEach
        void setUp() {
            stores(List.of("x:0", "x:1"), List.of("y:1"));
        }

        @Test
        public void theModelWritesItsOwnOutputAndLeavesTheOtherUnset() throws Exception {
            // given
            final SurrogateFitnessFunction surrogate = surrogate(List.of("x:0", "x:1"), List.of("y:1"));

            // when
            final TypedEObject result = surrogate.evaluate(candidate(5.0, 1.0));

            // then
            Assertions.assertEquals(3.0, result.eGetAsDouble(optimisationSpace.find("y:1").orElseThrow()));
            Assertions.assertFalse(result.eIsSet(optimisationSpace.find("y:0").orElseThrow()));
            Assertions.assertEquals(List.of("x:0", "x:1"), inputNamesOf(surrogate));
        }

        @Test
        public void inputsInAnotherOrderPredictTheSame() throws Exception {
            // when
            final TypedEObject given = surrogate(List.of("x:0", "x:1"), List.of("y:1")).evaluate(candidate(5.0, 1.0));
            final TypedEObject reversed = surrogate(List.of("x:1", "x:0"), List.of("y:1"))
                    .evaluate(candidate(5.0, 1.0));

            // then
            final EStructuralFeature y1 = optimisationSpace.find("y:1").orElseThrow();
            Assertions.assertEquals(given.eGetAsDouble(y1), reversed.eGetAsDouble(y1));
        }

        @Test
        public void anInputOutsideTheSearchSpaceIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> surrogate(List.of("x:0", "y:0"), List.of("y:1")));

            // then
            Assertions.assertTrue(e.getMessage().contains("'input-space' [y:0]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("search space"), e.getMessage());
        }

        @Test
        public void anOutputOutsideTheOptimisationSpaceIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> surrogate(List.of("x:0", "x:1"), List.of("x:2")));

            // then
            Assertions.assertTrue(e.getMessage().contains("'output-space' [x:2]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("optimisation space"), e.getMessage());
        }

        @Test
        public void anotherOutputThanTheModelsIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> surrogate(List.of("x:0", "x:1"), List.of("y:0")));

            // then
            Assertions.assertTrue(e.getMessage().contains("missing [y:1]"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("not in the model [y:0]"), e.getMessage());
        }

        @Test
        public void aMissingInputIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> surrogate(List.of("x:0"), List.of("y:1")));

            // then
            Assertions.assertTrue(e.getMessage().contains("missing [x:1]"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a model file without features (a foreign ONNX model)")
    class ForeignModel {
        @Test
        public void theConfiguredOrderIsUsed() throws Exception {
            // given
            Mockito.when(storages.featureNames(ArgumentMatchers.any())).thenReturn(Optional.empty());

            // when
            final SurrogateFitnessFunction surrogate = surrogate(List.of("x:1", "x:0"), List.of("y:1"));

            // then
            Assertions.assertEquals(List.of("x:1", "x:0"), inputNamesOf(surrogate));
        }
    }
}
