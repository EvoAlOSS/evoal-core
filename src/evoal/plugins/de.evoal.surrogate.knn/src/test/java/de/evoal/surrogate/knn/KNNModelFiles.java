package de.evoal.surrogate.knn;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import de.evoal.models.core.ecore.Space;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

/**
 * Loads the model files of the tests as a run loads them.
 */
final class KNNModelFiles {
    private KNNModelFiles() {
    }

    /**
     * @param file A model file.
     * @param inputs The input space of the model.
     * @param outputs The output space of the model.
     * @return The storage of the file, with the loader and the transformer of the prediction pipeline mocked. A file
     *   with a prediction pipeline needs the DL modules of its steps, so the files of the tests have none.
     */
    static PSONModelStorage storageOf(final File file, final Space inputs, final Space outputs) {
        final SurrogateModelTransformer transformer = Mockito.mock(SurrogateModelTransformer.class);
        Mockito.when(transformer.setSpace(ArgumentMatchers.any()))
               .thenReturn(transformer);
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);

        final PSONModelStorage storage = new PSONModelStorage(loader, transformer);
        storage.setLocation(file.toURI())
               .setSpaces(inputs, outputs);

        return storage;
    }

    /**
     * Copies a model file of the test resources without its prediction pipeline, which does not change the model.
     *
     * @param resource The name of the file in the package of this class.
     * @param folder The folder of the copy.
     * @return The copy.
     */
    static File withoutPredictionPipeline(final String resource, final Path folder) throws IOException {
        final JsonMapper mapper = JsonMapper.builder().build();
        final ObjectNode content;
        try(final InputStream is = KNNModelFiles.class.getResourceAsStream(resource)) {
            content = (ObjectNode) mapper.readTree(is);
        }
        content.remove("predictionPipeline");

        final File copy = folder.resolve(resource).toFile();
        mapper.writeValue(copy, content);

        return copy;
    }
}
