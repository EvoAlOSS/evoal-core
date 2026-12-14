package de.evoal.pipeline.impl.components.optimisation;

import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.models.ModelCandidates;

import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * Calculates the size and the depth of the model of a row (DL type {@code 'tree-measures'}), as the
 *   fitness function {@code 'model-measures'} does for a candidate. Both stay without a value in a
 *   row without a model.
 */
@Dependent
@Named("de.evoal.pipeline.optimisation.tree-measures")
public class TreeMeasures extends PipelineComponentImpl {
    @Inject
    private AttributeHelper attributes;

    /**
     * The data with the depth, {@code null} if it is not calculated.
     */
    private EStructuralFeature depth;

    /**
     * The data with the model.
     */
    private EStructuralFeature model;

    /**
     * The data with the size, {@code null} if it is not calculated.
     */
    private EStructuralFeature size;

    /**
     * Creates a step that is configured by {@link #init(EObject)}.
     */
    public TreeMeasures() {
    }

    /**
     * Creates a step without injection, e.g., for tests.
     */
    TreeMeasures(final @NonNull AttributeHelper attributes) {
        this.attributes = attributes;
    }

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        final EObject root = (EObject) object.eGet(model);
        if(root == null) {
            set(object, size, null);
            set(object, depth, null);

            return object;
        }

        final int sizeOfModel = ModelTrees.size(root);
        set(object, size, sizeOfModel);
        final int depthOfModel = ModelTrees.height(root);
        set(object, depth, depthOfModel);

        return object;
    }

    /**
     * @throws InitializationException if the model is no structured data that the step reads, or the size and
     *   the depth are both missing, the same data or not written by the step.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final EStructuralFeature modelData = attributes.lookup(configuration, "model");
        final String modelName = modelData.getName();
        model = getReads().find(modelName)
                          .orElseThrow(() -> notInStep("model", modelName, "read", "reads"));
        if(!(model instanceof EReference)) {
            throw new InitializationException("The 'model' of 'tree-measures' has to be structured data, but '"
                                              + modelName + "' is not.");
        }

        size = writtenData(configuration, "size");
        depth = writtenData(configuration, "depth");
        if(size == null && depth == null) {
            throw new InitializationException("'tree-measures' needs a 'size' or a 'depth'.");
        }
        if(size == depth) {
            throw new InitializationException("'size' and 'depth' of 'tree-measures' name the same data '"
                                              + size.getName() + "'.");
        }

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The step only changes the row.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    private static InitializationException notInStep(final String attribute, final String name, final String participle,
                                                     final String keyword) {
        return new InitializationException("The data '" + name + "' of '" + attribute + "' is not " + participle
                                           + " by the step 'tree-measures'. Add it to its " + keyword + ".");
    }

    /**
     * Sets the data to the value, or unsets it for {@code null}.
     */
    private static void set(final TypedEObject row, final EStructuralFeature feature, final Integer value) {
        if(feature == null) {
            return;
        }
        if(value == null) {
            row.eUnset(feature);
            return;
        }

        final EClassifier type = feature.getEType();
        final Object converted = NumericConversions.toType(value, type);
        row.eSet(feature, converted);
    }

    /**
     * @return The written data of the attribute, {@code null} if the attribute is not set.
     */
    private EStructuralFeature writtenData(final EObject configuration, final String attribute)
            throws InitializationException {
        final Optional<Object> value = ModelCandidates.optionalValue(configuration, attribute);
        if(value.isEmpty()) {
            return null;
        }

        final EStructuralFeature data = (EStructuralFeature) value.get();
        final String name = data.getName();

        return getWrites().find(name)
                          .orElseThrow(() -> notInStep(attribute, name, "written", "writes"));
    }
}
