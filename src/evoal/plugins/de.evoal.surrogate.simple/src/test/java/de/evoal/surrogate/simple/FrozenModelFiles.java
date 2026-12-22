package de.evoal.surrogate.simple;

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

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

/**
 * The frozen model files of the readers' tests, the guard against a format change without a raised format revision:
 *   a frozen model file of the current revision of each model type loads and predicts the values that the model
 *   predicted when the file was written. The files are never regenerated. If a test fails, the format or the meaning
 *   of the model file changed, so the revision of the model type rises and the new revision gets a new frozen file.
 */
@Getter
public final class FrozenModelFiles {
    private final EAttribute x0 = attribute("x:0");
    private final EAttribute x1 = attribute("x:1");
    private final EAttribute y0 = attribute("y:0");
    private final EAttribute y1 = attribute("y:1");
    private final Space space = space(x0, x1, y0, y1);
    private final Space oneInput = space.subSpace(Stream.of(x0));
    private final Space oneOutput = space.subSpace(Stream.of(y0));
    private final Space twoInputs = space.subSpace(Stream.of(x0, x1));
    private final Space twoOutputs = space.subSpace(Stream.of(y0, y1));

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
     * Loads a model file of the test resources as a run loads it, with the loader and the transformer of the
     *   prediction pipeline mocked, since the frozen files have no prediction pipeline.
     *
     * @param reader The reader of the model type.
     * @param resource The frozen model file, in the test resources of this package.
     * @param inputs The inputs of the model.
     * @param outputs The outputs of the model.
     * @return The loaded model.
     * @throws URISyntaxException if the resource has no valid location.
     */
    @SuppressWarnings("rawtypes")
    public ModelFunction load(final AbstractPSONReader reader, final String resource, final Space inputs,
                              final Space outputs) throws URISyntaxException {
        final SurrogateModelTransformer transformer = Mockito.mock(SurrogateModelTransformer.class);
        Mockito.when(transformer.setSpace(ArgumentMatchers.any()))
               .thenReturn(transformer);
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        final URI location = FrozenModelFiles.class.getResource(resource)
                                                   .toURI();
        final File file = new File(location);

        final PSONModelStorage storage = new PSONModelStorage(loader, transformer);
        storage.setLocation(file.toURI())
               .setSpaces(inputs, outputs);
        reader.setSpace(inputs, outputs);
        reader.setStorage(storage);

        return reader.load();
    }

    /**
     * @return The outputs that the model predicts at (x:0, x:1).
     */
    public TypedEObject predict(final ModelFunction function, final double x0Value, final double x1Value) {
        final TypedEObject input = space.newEObject();
        input.eSet(x0, x0Value);
        input.eSet(x1, x1Value);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output;
    }
}
