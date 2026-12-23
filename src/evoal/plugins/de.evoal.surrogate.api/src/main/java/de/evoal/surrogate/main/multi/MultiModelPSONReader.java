package de.evoal.surrogate.main.multi;

import java.io.File;
import java.net.URI;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;

import org.eclipse.emf.ecore.EStructuralFeature;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import de.evoal.models.core.ecore.Space;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.FormatRevision;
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
 *   storage in memory with the embedded part (see {@link MultiModelParts}). The format revisions of
 *   the PSON parts are checked before the state of the file is deserialised, as the reader of a
 *   model file checks its own, so that a part of another revision stops with the error that asks to
 *   train the model again instead of deserialising its old state.
 * <p>
 * The reader extends the raw {@link AbstractPSONReader}: the readers are looked up by name as
 *   raw {@code ModelReader}.
 */
@Dependent
@Named("de.evoal.surrogate.ml.multi-model-reader-pson")
@SuppressWarnings("rawtypes")
public class MultiModelPSONReader extends AbstractPSONReader {
    /**
     * The format of a part that its state stores in the file of the multi-model.
     */
    private static final String PSON = "pson";

    /**
     * The key of the value of an entry of a part.
     */
    private static final String VALUE = "value";

    @Inject
    private ModelFunctionFactory functionFactory;

    @Inject
    private ModelStorageFactory storageFactory;

    /**
     * Checks the format revision of every PSON part of a model file that is not loaded yet, from the content of the
     *   file without its state, as {@link PSONModelStorage#readFormatRevision()} reads the revision of the file. A
     *   loaded multi-model and one in memory have their parts deserialised, and the readers of the parts check them.
     *   An ONNX part names its revision in the model information of its content, which its reader checks.
     *
     * @throws IllegalStateException naming the file of the multi-model, the part, its model type and the revisions
     *   if the reader of the part does not read its format revision, or naming the file and the part if its model
     *   type or format revision cannot be read.
     */
    @Override
    protected void checkBeforeLoading() {
        if(storage.getConfiguration().isPresent()) {
            return;
        }

        final JsonNode information = storage.readInformation();
        final JsonNode parts = partsOf(information);
        for(int index = 0; index < parts.size(); ++index) {
            final JsonNode part = parts.get(index);
            requireReadablePart(index, part);
        }
    }

    /**
     * @param index The position of the part in the multi-model, from 0.
     * @param model The model type of the part, {@code null} if it is unknown.
     * @return The part for a message, e.g. {@code part 1 ('<model type>') of the multi-model in the model file
     *   '<file>'}.
     */
    private String describePart(final int index, final String model) {
        final String number = String.valueOf(index + 1);
        final String type = model == null ? "" : " ('" + model + "')";
        final String multiModel = describe(storage);

        return "part " + number + type + " of the multi-model in the " + multiModel;
    }

    /**
     * @return The features of the space with the given names, in their order.
     * @throws IllegalStateException if a name is no feature of the space.
     */
    private static Space features(final Space space, final List<Object> names, final String kind) {
        final List<EStructuralFeature> features = new ArrayList<>();
        for(final Object name : names) {
            final EStructuralFeature feature = space.find((String) name)
                                                    .orElseThrow(() -> new IllegalStateException(
                                                            "The " + kind + " '" + name + "' of a part is no " + kind
                                                            + " of the multi-model."));
            features.add(feature);
        }

        return space.subSpace(features);
    }

    /**
     * @return The location of the file of the multi-model, empty for a multi-model in memory.
     */
    private Optional<URI> fileOfTheMultiModel() {
        return storage.getFile()
                      .map(File::toURI);
    }

    /**
     * @param information The content of the file of the multi-model.
     * @return The parts of the content, as the dictionaries of {@link MultiModelParts}, empty if the content has no
     *   parts, which {@link #read(int)} reports.
     */
    private static JsonNode partsOf(final JsonNode information) {
        for(final JsonNode entry : information.path("state")) {
            final JsonNode name = entry.path("name");
            if(name.isString() && MultiModelParts.PARTS.equals(name.asString())) {
                return entry.path(VALUE);
            }
        }

        return JsonNodeFactory.instance.arrayNode();
    }

    /**
     * @throws IllegalStateException if the file has no parts or a part cannot be read, e.g. because the reader of
     *   its model type does not read its format revision.
     */
    @Override
    @SuppressWarnings("unchecked")
    protected @NonNull MultiModelFunction read(final int revision) {
        final SurrogateConfiguration configuration = (SurrogateConfiguration) storage.getConfiguration().orElseThrow();
        final Parameter partsParameter = configuration.getState()
                                                      .stream()
                                                      .filter(p -> MultiModelParts.PARTS.equals(p.getName()))
                                                      .findFirst()
                                                      .orElseThrow(() -> new IllegalStateException(
                                                              "The multi-model file has no parts."));

        final List<ModelFunction> parts = new ArrayList<>();
        final List<Object> entries = (List<Object>) partsParameter.getValue();
        for(int index = 0; index < entries.size(); ++index) {
            final Map<String, Object> entry = (Map<String, Object>) entries.get(index);
            final ModelFunction part = toPart(index, entry);
            parts.add(part);
        }

        final Space inputs = getInput();
        final Space outputs = getOutput();

        return new MultiModelFunction(inputs, outputs, parts);
    }

    /**
     * @return The reader of the model type for the storage of a part.
     * @throws IllegalStateException if the model type has no reader for the format.
     */
    private ModelReader readerOf(final ModelStorage storage, final String model, final String format) {
        return functionFactory.reader(storage, model)
                              .orElseThrow(() -> new IllegalStateException("The model type '" + model + "' has no "
                                                                           + "reader for '" + format + "'."));
    }

    /**
     * Checks the format revision of a PSON part in the content of the file of the multi-model.
     *
     * @param index The position of the part, from 0.
     * @param part The dictionary of the part in the content of the file.
     * @throws IllegalStateException naming the file of the multi-model, with the advice of the reader of the part, if
     *   that reader does not read its format revision, or naming the file if its model type or format revision cannot
     *   be read.
     */
    @SuppressWarnings("unchecked")
    private void requireReadablePart(final int index, final JsonNode part) {
        final JsonNode format = part.path(MultiModelParts.FORMAT)
                                    .path(VALUE);
        if(!format.isString() || !PSON.equals(format.asString())) {
            return;
        }

        // the part as the model information of a model file, which FormatRevision reads
        final JsonNode name = part.path(MultiModelParts.MODEL)
                                  .path(VALUE);
        final JsonNode formatRevision = part.path(MultiModelParts.FORMAT_REVISION)
                                            .path(VALUE);
        final ObjectNode information = JsonNodeFactory.instance.objectNode();
        if(!name.isMissingNode()) {
            information.set("name", name);
        }
        if(!formatRevision.isMissingNode()) {
            information.set(FormatRevision.KEY, formatRevision);
        }

        final FormatRevision stored;
        try {
            stored = FormatRevision.of(information);
        } catch(final IllegalStateException e) {
            final String model = name.isString() ? name.asString() : null;
            throw unreadableRevision(index, model, e);
        }

        final String model = stored.modelType();
        final Space inputs = getInput();
        final Space outputs = getOutput();
        final ModelStorage partStorage = storageFactory.createInMemory(PSON, inputs, outputs);
        final ModelReader reader = readerOf(partStorage, model, PSON);
        if(reader instanceof AbstractPSONReader psonReader) {
            final String multiModel = describe(storage);
            final SortedSet<Integer> readable = psonReader.getReadableFormatRevisions();
            stored.requireReadable(multiModel, readable, psonReader::adviceForRevision);
        }
    }

    @SuppressWarnings("unchecked")
    private ModelFunction toPart(final int index, final Map<String, Object> entry) {
        final String model = (String) entry.get(MultiModelParts.MODEL);
        final String format = (String) entry.get(MultiModelParts.FORMAT);
        final Space inputs = features(getInput(), (List<Object>) entry.get(MultiModelParts.INPUTS), "input");
        final Space outputs = features(getOutput(), (List<Object>) entry.get(MultiModelParts.OUTPUTS), "output");

        final ModelStorage storage = storageFactory.createInMemory(format, inputs, outputs);
        if(storage instanceof PSONModelStorage pson) {
            // the messages of the part name the file of the multi-model
            fileOfTheMultiModel().ifPresent(pson::setLocation);

            final Object partRevision = entry.get(MultiModelParts.FORMAT_REVISION);
            if(partRevision != null && !(partRevision instanceof Integer)) {
                final IllegalStateException cause = new IllegalStateException("The '" + FormatRevision.KEY + "' of "
                                                                              + "the part is no integer: "
                                                                              + partRevision + ".");
                throw unreadableRevision(index, model, cause);
            }

            final SurrogateConfiguration part = new SurrogateConfiguration();
            part.setName(model);
            part.setFormatRevision((Integer) partRevision);
            part.setInputData(inputs);
            part.setOutputData(outputs);
            final Map<String, Object> state = (Map<String, Object>) entry.get(MultiModelParts.STATE);
            for(final Map.Entry<String, Object> value : state.entrySet()) {
                part.getState().add(Parameter.from(value.getKey(), value.getValue()));
            }
            pson.setConfiguration(part);
        } else if(storage instanceof ONNXModelStorage onnx) {
            // the messages of the part name the file of the multi-model
            fileOfTheMultiModel().ifPresent(onnx::setLocation);
            onnx.setContent(Base64.getDecoder().decode((String) entry.get(MultiModelParts.CONTENT)));
        } else {
            throw new IllegalStateException("A part of a multi-model cannot be read from '" + format + "'.");
        }

        final ModelReader reader = readerOf(storage, model, format);

        return reader.load();
    }

    /**
     * @param index The position of the part, from 0.
     * @param model The model type of the part, {@code null} if it is unknown.
     * @param cause Why the format revision cannot be read.
     * @return The exception for a part whose format revision cannot be read, naming the file of the multi-model and
     *   the part.
     */
    private IllegalStateException unreadableRevision(final int index, final String model,
                                                     final IllegalStateException cause) {
        final String part = describePart(index, model);

        return new IllegalStateException("Failed to read the format revision of the " + part + ".", cause);
    }
}
