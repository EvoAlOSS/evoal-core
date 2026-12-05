package de.evoal.surrogate.api.cdi;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;

import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.ModelStorageFactory;

/**
 * Loads the trained models that the surrogates and the {@code 'trained-model'} steps of a run
 *   use. A model is loaded once per model file and pair of spaces, so that two users of the same
 *   file with the same features share one model function, and two users with different
 *   features get one each.
 */
@ApplicationScoped
@Slf4j
public class SurrogateProducer {

    @Inject
    private ModelFunctionFactory factory;

    @Inject
    private ModelStorageFactory storages;

    /**
     * The loaded models by model file and features.
     */
    private final Map<Key, ModelFunctionData> functionCache = new HashMap<>();

    /**
     * The key of a loaded model: the absolute model file and the names of the input and output
     *   features in the order that the model was loaded with.
     */
    record Key(File file, List<String> inputs, List<String> outputs) {
        static Key of(final File file, final Space input, final Space output) {
            return new Key(file.getAbsoluteFile(), namesOf(input), namesOf(output));
        }

        private static List<String> namesOf(final Space space) {
            return space.stream().map(EStructuralFeature::getName).toList();
        }
    }

    /**
     * Creates the producer, the factories are injected.
     */
    public SurrogateProducer() {
    }

    /**
     * Creates the producer with the given factories, e.g. for tests.
     */
    SurrogateProducer(final ModelFunctionFactory factory, final ModelStorageFactory storages) {
        this.factory = factory;
        this.storages = storages;
    }

    /**
     * Loads a trained model from file, or returns the model loaded before from the same file
     *   with the same spaces.
     *
     * @param file The model file.
     * @param input The model's input features, in the order of the model file.
     * @param output The model's output features, in the order of the model file.
     * @return The loaded model.
     * @throws IllegalArgumentException if the file does not exist or cannot be read.
     */
    public ModelFunctionData load(final @NonNull File file, final @NonNull Space input, final @NonNull Space output) {
        final Key key = Key.of(file, input, output);
        final ModelFunctionData cached = functionCache.get(key);
        if(cached != null) {
            log.info("Using the model of {} loaded before for the inputs {} and outputs {}.",
                     file, key.inputs(), key.outputs());
            return cached;
        }

        log.info("Loading the model of {} for the inputs {} and outputs {}.", file, key.inputs(), key.outputs());
        requireReadable(file);
        final ModelFunctionData function = factory.load(file.toURI(), input, output);
        functionCache.put(key, function);

        return function;
    }

    /**
     * Reads the names of the input and output features that a model file stores, without
     *   loading the model.
     *
     * @param file The model file.
     * @return The names in the order of the model file, empty if the file stores none (a foreign
     *   ONNX model).
     * @throws IllegalArgumentException if the file does not exist or cannot be read.
     * @throws IllegalStateException if the file is no model file.
     */
    public Optional<FeatureNames> featureNames(final @NonNull File file) {
        requireReadable(file);

        return storages.featureNames(file.toURI());
    }

    private static void requireReadable(final File file) {
        if(!file.exists()) {
            throw new IllegalArgumentException("Cannot find the model file '" + file.getAbsolutePath() + "'.");
        }
        if(!file.canRead()) {
            throw new IllegalArgumentException("Cannot read the model file '" + file.getAbsolutePath() + "'.");
        }
    }
}
