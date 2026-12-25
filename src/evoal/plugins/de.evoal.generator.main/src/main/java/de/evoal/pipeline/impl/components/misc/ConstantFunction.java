package de.evoal.pipeline.impl.components.misc;

import java.util.Iterator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.Requirements;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The step {@code constants}: writes one constant value into each written data of a row.
 */
@Dependent
@Named("de.evoal.pipeline.misc.constants")
public class ConstantFunction extends CalculatingComponent {
    private double [] constants = {};

    @Inject
    private AttributeEvaluator evaluator;

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        final Iterator<EStructuralFeature> iterator = getWrites().iterator();
        int constantIndex = 0;

        while(iterator.hasNext()) {
            obj.eSet(iterator.next(), constants[constantIndex++]);
        }

        return obj;
    }

    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        constants = evaluator.attributeToDoubleArray(configuration, "constants");

        Requirements.requireSize(getWrites(), constants.length);

        return this;
    }
}
