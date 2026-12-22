package de.evoal.surrogate.main.multi;

import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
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
import de.evoal.surrogate.api.io.ModelStorage;
import de.evoal.surrogate.api.io.ModelStorageFactory;
import de.evoal.surrogate.api.io.ModelWriter;
import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * Writes a multi-model as PSON. Every part is stored with the writer of its own model type in a
 *   storage in memory, as PSON if the type can be stored as PSON, otherwise as ONNX, and its
 *   result is embedded in the state of the file (see {@link MultiModelParts}). A PSON part keeps the
 *   format revision of its model type next to its state, an ONNX part in the model information of its
 *   content.
 */
@Dependent
@Named("de.evoal.surrogate.ml.multi-model-writer-pson")
public class MultiModelPSONWriter extends AbstractPSONWriter {
    @Inject
    private ModelFunctionFactory functionFactory;

    @Inject
    private ModelStorageFactory storageFactory;

    @Override
    protected void toConfiguration(final @NonNull ModelFunction function,
                                   final @NonNull SurrogateConfiguration configuration) {
        final MultiModelFunction multiModel = (MultiModelFunction) function;

        final List<Object> parts = new ArrayList<>();
        for(final ModelFunction part : multiModel.getParts()) {
            parts.add(toPart(part));
        }

        configuration.getState().add(Parameter.from(MultiModelParts.PARTS, parts));
    }

    /**
     * @return The dictionary of the part.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private Map<String, Object> toPart(final ModelFunction part) {
        final String format = formatOf(part.getModelName());
        final ModelStorage storage = storageFactory.createInMemory(format, part.getInput(), part.getOutput());
        final ModelWriter writer = functionFactory.writer(storage, part.getModelName());
        writer.store(part);

        final Map<String, Object> entry = new LinkedHashMap<>();
        entry.put(MultiModelParts.MODEL, part.getModelName());

        if(storage instanceof PSONModelStorage pson) {
            final SurrogateConfiguration stored = pson.getConfiguration().orElseThrow();
            final int partRevision = formatRevisionOf(stored);
            entry.put(MultiModelParts.FORMAT_REVISION, partRevision);
            putFeatures(entry, part, format);

            final Map<String, Object> state = new LinkedHashMap<>();
            for(final Parameter parameter : stored.getState()) {
                state.put(parameter.getName(), parameter.getValue());
            }
            entry.put(MultiModelParts.STATE, state);
        } else if(storage instanceof ONNXModelStorage onnx) {
            putFeatures(entry, part, format);
            entry.put(MultiModelParts.CONTENT, Base64.getEncoder().encodeToString(onnx.getContent().orElseThrow()));
        } else {
            throw new IllegalStateException("A part of a multi-model cannot be stored as '" + format + "'.");
        }

        return entry;
    }

    /**
     * @param stored The configuration that the writer of a part stored.
     * @return The format revision that the writer wrote.
     * @throws IllegalStateException naming the model type if the writer wrote none, since the file would have no
     *   valid revision.
     */
    private static int formatRevisionOf(final SurrogateConfiguration stored) {
        final Integer revision = stored.getFormatRevision();
        if(revision == null) {
            throw new IllegalStateException("The writer of the model type '" + stored.getName() + "' wrote no format "
                                            + "revision, so its part of a multi-model cannot be stored.");
        }

        return revision;
    }

    /**
     * Adds the inputs, the outputs and the format of a part to its dictionary.
     */
    private static void putFeatures(final Map<String, Object> entry, final ModelFunction part, final String format) {
        entry.put(MultiModelParts.INPUTS, namesOf(part.getInput()));
        entry.put(MultiModelParts.OUTPUTS, namesOf(part.getOutput()));
        entry.put(MultiModelParts.FORMAT, format);
    }

    /**
     * @return The first format of {@link MultiModelLearner#PART_FORMATS} that the model type can
     *   be stored in.
     * @throws IllegalStateException if it can be stored in none of them.
     */
    private String formatOf(final String modelName) {
        final List<String> formats = functionFactory.writableFormats(modelName);

        return MultiModelLearner.PART_FORMATS.stream()
                                             .filter(formats::contains)
                                             .findFirst()
                                             .orElseThrow(() -> new IllegalStateException(
                                                     "The model type '" + modelName + "' cannot be a part of a "
                                                     + "multi-model."));
    }

    private static List<Object> namesOf(final Space space) {
        return new ArrayList<>(space.stream().map(EStructuralFeature::getName).toList());
    }
}
