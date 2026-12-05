package de.evoal.surrogate.main.optimisation;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;

import de.evoal.surrogate.api.cdi.SurrogateProducer;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.SurrogateModelProvider;
import de.evoal.surrogate.api.io.FeatureNames;
import de.evoal.surrogate.api.io.ModelSpaces;
import de.evoal.surrogate.api.io.ModelSpaces.Origin;

/**
 * Surrogate-based fitness function for optimisation. Its evaluations are counted as
 *   {@link EvaluationSource#SURROGATE} evaluations.
 * <p>
 * The model reads its {@code 'input-space'} from the candidate and writes its
 *   {@code 'output-space'} into the result. The other features of the optimisation space stay
 *   unset, e.g. for the other parts of a {@code 'mixed-function'}.
 */
@Dependent @Named("de.evoal.surrogate.optimisation.surrogate")
@Slf4j
public class SurrogateFitnessFunction extends OptimisationFunctionImpl
                                      implements EvaluationSourceProvider, SurrogateModelProvider {

    @Inject
    private AttributeHelper attribute;

    private ModelFunctionData memento;

    @Inject @Named("search-space")
    private Space searchSpace;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    @Inject
    private SurrogateProducer producer;

    @Override
    public Set<EvaluationSource> getEvaluationSources() {
        return Set.of(EvaluationSource.SURROGATE);
    }

    @Override
    public ModelFunctionData getModelFunctionData() {
        return memento;
    }

    @Override
    public TypedEObject evaluate(final TypedEObject input) {
        final TypedEObject output = optimisationSpace.newEObject();

        memento.predict(input, output);

        log.debug(" {} -> {}.", input, output);

        return output;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The surrogate is thread-safe iff its prediction pipeline is, i.e. the model function and
     *   every step of the pipeline.
     */
    @Override
    public boolean isThreadSafe() {
        return memento.pipeline().isThreadSafe();
    }

    /**
     * Loads the model of the {@code 'model-file'} for the configured {@code 'input-space'} and
     *   {@code 'output-space'}. The inputs must be variables of the search space and the outputs
     *   features of the optimisation space, and both must name exactly the inputs and outputs of
     *   the model, in any order. The model reads and writes them in the order of the model file.
     *   A foreign ONNX model stores no features, so its features are taken as configured.
     *
     * @throws IllegalArgumentException if the model file cannot be read, or the configured
     *   features do not fit the spaces or the model.
     */
    @Override
    public OptimisationFunction init(final EObject configuration) {
        final String surrogateConfiguration = attribute.lookup(configuration, "model-file");
        final File file = new File(surrogateConfiguration);

        log.info("Loading function from {}.", surrogateConfiguration);

        final List<EStructuralFeature> input = attribute.lookup(configuration, "input-space");
        final List<EStructuralFeature> output = attribute.lookup(configuration, "output-space");

        final Optional<FeatureNames> stored = producer.featureNames(file);
        final Optional<List<String>> storedInputs = stored.map(FeatureNames::inputs);
        final Optional<List<String>> storedOutputs = stored.map(FeatureNames::outputs);
        final List<String> inputNames = ModelSpaces.namesOf(input);
        final List<String> outputNames = ModelSpaces.namesOf(output);
        final Origin inputOrigin = new Origin("surrogate", file, "input-space", "search space");
        final Origin outputOrigin = new Origin("surrogate", file, "output-space", "optimisation space");

        final Space inputSpace = ModelSpaces.modelSpace(inputOrigin, inputNames, storedInputs, searchSpace);
        final Space outputSpace = ModelSpaces.modelSpace(outputOrigin, outputNames, storedOutputs, optimisationSpace);

        memento = producer.load(file, inputSpace, outputSpace);
        final String safety = isThreadSafe() ? "is" : "is not";
        log.info("Function is {}; it {} thread-safe.", memento.function(), safety);

        // the evaluations create objects of the optimisation space in parallel
        final EClass candidates = optimisationSpace.getEClass();
        ConcurrentEClassAccess.prepare(candidates);
        return this;
    }
}
