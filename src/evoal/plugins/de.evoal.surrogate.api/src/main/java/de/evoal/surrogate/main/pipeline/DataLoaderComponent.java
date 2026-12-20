package de.evoal.surrogate.main.pipeline;

import java.util.List;
import java.util.stream.Stream;

import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineSource;
import de.evoal.pipeline.api.model.StructuredData;

import de.evoal.surrogate.api.training.TrainingTaskHelper;

/**
 * Base class of the sources {@code 'training-data-loader'} and {@code 'test-data-loader'}: streams
 *   the files of an attribute with the features {@code 'input-features'} and
 *   {@code 'output-features'}.
 */
@Slf4j
abstract class DataLoaderComponent extends PipelineComponentImpl implements PipelineSource {
    @Inject
    private AttributeHelper attributes;

    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The input features followed by the output features.
     */
    private List<EStructuralFeature> features;

    /**
     * The files to read.
     */
    private List<String> files;

    /**
     * The name of the attribute that names the files, e.g. {@code training-files}.
     */
    private final String filesAttribute;

    @Inject
    private TrainingTaskHelper helper;

    /**
     * The name of the DL type of the step, e.g. {@code training-data-loader}.
     */
    private final String loaderName;

    /**
     * The rows to stream.
     */
    private Stream<@NonNull TypedEObject> stream = null;

    /**
     * @param loaderName The name of the DL type of the step, e.g. {@code training-data-loader}.
     * @param filesAttribute The name of the attribute that names the files, e.g. {@code training-files}.
     */
    protected DataLoaderComponent(final String loaderName, final String filesAttribute) {
        this.loaderName = loaderName;
        this.filesAttribute = filesAttribute;
    }

    @Override
    public @NonNull TypedEObject apply(@NonNull TypedEObject object) {
        throw new IllegalStateException();
    }

    @Override
    public void close() {
        stream = null;
    }

    /**
     * @throws InitializationException if the files are no array of names or a feature is structured data,
     *   before a file is opened.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final Object filesValue = evaluator.attributeToJava(configuration, filesAttribute,
                                                            EcorePackage.Literals.EJAVA_OBJECT);
        files = stringsOf(filesValue);
        final List<EStructuralFeature> inputs = attributes.lookup(configuration, "input-features");
        final List<EStructuralFeature> outputs = attributes.lookup(configuration, "output-features");
        features = Stream.concat(inputs.stream(), outputs.stream()).toList();

        final Space space = getPipelineSpace().subSpace(features);
        final List<String> models = StructuredData.namesIn(space);
        if(!models.isEmpty()) {
            final String message = StructuredData.messageFor("'" + loaderName + "' cannot read", models,
                                                             "Remove it from the input and output features.");
            throw new InitializationException(message);
        }

        return this;
    }

    /**
     * Loads the rows of the files with the helper.
     *
     * @param helper Loads and records the data.
     * @param context The state of the interpreter.
     * @param files The files to read.
     * @param features The input features followed by the output features.
     * @return The rows.
     */
    protected abstract Stream<@NonNull TypedEObject> load(TrainingTaskHelper helper, InterpreterState context,
                                                          List<String> files, List<EStructuralFeature> features);

    @Override
    public PipelineComponent setContext(@NonNull InterpreterState context) {
        stream = load(helper, context, files, features);

        return super.setContext(context);
    }

    private List<String> stringsOf(final Object value) throws InitializationException {
        if(!(value instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
            throw new InitializationException("'" + filesAttribute + "' of '" + loaderName
                                              + "' must be an array of file names, e.g. [\"data.json\"].");
        }

        return list.stream()
                   .map(String.class::cast)
                   .toList();
    }

    @Override
    public @NonNull Stream<@NonNull TypedEObject> toStream() {
        log.info("Generating the data stream of '{}' for space {}.", loaderName, getPipelineSpace());

        return stream;
    }
}
