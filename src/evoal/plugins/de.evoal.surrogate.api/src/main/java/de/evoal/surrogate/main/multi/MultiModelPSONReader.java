package de.evoal.surrogate.main.multi;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EStructuralFeature;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Reads a multi-model from PSON. Every part is read by the reader of its own model type from a
 *   storage in memory with the embedded part (see {@link MultiModelParts}).
 * <p>
 * The reader extends the raw {@link AbstractPSONReader}: the readers are looked up by name as
 *   raw {@code ModelReader}.
 */
@Dependent
@Named("de.evoal.surrogate.ml.multi-model-reader-pson")
@SuppressWarnings("rawtypes")
public class MultiModelPSONReader extends AbstractPSONReader {
    @Inject
    private ModelFunctionFactory functionFactory;

    @Inject
    private ModelStorageFactory storageFactory;

    /**
     * @throws IllegalStateException if the file has no parts or a part cannot be read.
     */
    @Override
    @SuppressWarnings("unchecked")
    public @NonNull MultiModelFunction load() {
        final SurrogateConfiguration configuration = (SurrogateConfiguration) storage.getConfiguration().orElseThrow();
        final Parameter partsParameter = configuration.getState()
                                                      .stream()
                                                      .filter(p -> MultiModelParts.PARTS.equals(p.getName()))
                                                      .findFirst()
                                                      .orElseThrow(() -> new IllegalStateException("The multi-model file has no parts."));

        final List<ModelFunction> parts = new ArrayList<>();
        for(final Object part : (List<Object>) partsParameter.getValue()) {
            parts.add(toPart((Map<String, Object>) part));
        }

        return new MultiModelFunction(getInput(), getOutput(), parts);
    }

    @SuppressWarnings("unchecked")
    private ModelFunction toPart(final Map<String, Object> entry) {
        final String model = (String) entry.get(MultiModelParts.MODEL);
        final String format = (String) entry.get(MultiModelParts.FORMAT);
        final Space inputs = features(getInput(), (List<Object>) entry.get(MultiModelParts.INPUTS), "input");
        final Space outputs = features(getOutput(), (List<Object>) entry.get(MultiModelParts.OUTPUTS), "output");

        final ModelStorage storage = storageFactory.createInMemory(format, inputs, outputs);
        if(storage instanceof PSONModelStorage pson) {
            final SurrogateConfiguration part = new SurrogateConfiguration();
            part.setName(model);
            part.setInputData(inputs);
            part.setOutputData(outputs);
            for(final Map.Entry<String, Object> value : ((Map<String, Object>) entry.get(MultiModelParts.STATE)).entrySet()) {
                part.getState().add(Parameter.from(value.getKey(), value.getValue()));
            }
            pson.setConfiguration(part);
        } else if(storage instanceof ONNXModelStorage onnx) {
            onnx.setContent(Base64.getDecoder().decode((String) entry.get(MultiModelParts.CONTENT)));
        } else {
            throw new IllegalStateException("A part of a multi-model cannot be read from '" + format + "'.");
        }

        final ModelReader reader = functionFactory.reader(storage, model)
                                                  .orElseThrow(() -> new IllegalStateException("The model type '" + model + "' has no reader for '" + format + "'."));

        return reader.load();
    }

    /**
     * @return The features of the space with the given names, in their order.
     * @throws IllegalStateException if a name is no feature of the space.
     */
    private static Space features(final Space space, final List<Object> names, final String kind) {
        final List<EStructuralFeature> features = new ArrayList<>();
        for(final Object name : names) {
            features.add(space.find((String) name)
                              .orElseThrow(() -> new IllegalStateException("The " + kind + " '" + name + "' of a part is no " + kind + " of the multi-model.")));
        }

        return space.subSpace(features);
    }
}
