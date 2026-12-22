package de.evoal.surrogate.smile;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.stream.Stream;

import lombok.Getter;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

/**
 * The frozen model files of the readers' tests, the guard against a format change without a raised format revision:
 *   a frozen model file of the current revision of each model type loads and predicts the values that the model
 *   predicted when the file was written. The files are never regenerated. If a test fails, the format or the meaning
 *   of the model file changed, so the revision of the model type rises and the new revision gets a new frozen file.
 *   The predictions may differ in the last digits between platforms, because the kernels use {@code Math.exp}, the
 *   Gaussian process factorises its kernel matrix again and ONNX Runtime sums in its own order, so they are compared
 *   with a relative tolerance of {@value #TOLERANCE}.
 */
@Getter
public final class FrozenModelFiles {
    /**
     * The relative tolerance of the predictions.
     */
    public static final double TOLERANCE = 1e-9;

    private final EAttribute x = attribute("x:0");
    private final EAttribute y = attribute("y:0");
    private final Space space = space(x, y);
    private final Space inputs = space.subSpace(Stream.of(x));
    private final Space outputs = space.subSpace(Stream.of(y));

    private static EAttribute attribute(final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(EcorePackage.Literals.EDOUBLE);
        feature.setUnsettable(true);

        return feature;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * Asserts that a prediction equals the stored value within the relative tolerance {@value #TOLERANCE}.
     */
    public static void assertClose(final double expected, final double actual) {
        final double scale = Math.max(1.0, Math.abs(expected));

        Assertions.assertEquals(expected, actual, TOLERANCE * scale);
    }

    /**
     * Loads a PSON model file of the test resources as a run loads it, with the loader and the transformer of the
     *   prediction pipeline mocked, since the frozen files have no prediction pipeline.
     *
     * @param reader The reader of the model type.
     * @param resource The frozen model file, in the test resources of this package.
     * @return The loaded model.
     * @throws URISyntaxException if the resource has no valid location.
     */
    public ModelFunction loadPson(final ModelReader<?, ?> reader, final String resource) throws URISyntaxException {
        return load(reader, new PSONModelStorage(loader(), transformer()), resource);
    }

    /**
     * Loads an ONNX model file of the test resources as a run loads it, see {@link #loadPson}.
     */
    public ModelFunction loadOnnx(final ModelReader<?, ?> reader, final String resource) throws URISyntaxException {
        return load(reader, new ONNXModelStorage(loader(), transformer()), resource);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ModelFunction load(final ModelReader reader, final ModelStorage storage, final String resource)
            throws URISyntaxException {
        final URI location = FrozenModelFiles.class.getResource(resource)
                                                   .toURI();
        final File file = new File(location);
        storage.setLocation(file.toURI())
               .setSpaces(inputs, outputs);
        reader.setSpace(inputs, outputs);
        reader.setStorage(storage);

        return reader.load();
    }

    private static DefinitionModuleLoader loader() {
        return Mockito.mock(DefinitionModuleLoader.class);
    }

    private static SurrogateModelTransformer transformer() {
        final SurrogateModelTransformer transformer = Mockito.mock(SurrogateModelTransformer.class);
        Mockito.when(transformer.setSpace(ArgumentMatchers.any()))
               .thenReturn(transformer);

        return transformer;
    }

    /**
     * @return The input x:0 = value.
     */
    public TypedEObject at(final double value) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, value);

        return input;
    }

    /**
     * @return The prediction of y:0 at x:0 = value.
     */
    public double predict(final ModelFunction function, final double value) {
        final TypedEObject output = space.newEObject();
        function.apply(at(value), output);

        return output.eGetAsDouble(y);
    }
}
