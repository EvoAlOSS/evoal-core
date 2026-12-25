package de.evoal.pipeline.impl.components.misc;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.Getter;
import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The step {@code 'limit'}: passes on the first {@code count} rows, the internal step of
 *   {@code write ... with n samples}.
 */
@Dependent
@Named("de.evoal.pipeline.misc.limit")
public class Limit extends PipelineComponentImpl {
    @Inject
    private AttributeEvaluator evaluator;

    @Getter
    private int limit;

    /**
     * Creates a limit that is configured by {@link #init(EObject)}.
     */
    public Limit() {
    }

    /**
     * Creates a configured limit, e.g., for tests.
     *
     * @param limit The number of rows passed on.
     */
    public Limit(final int limit) {
        this.limit = limit;
    }

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject obj) {
        return obj;
    }

    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        limit = evaluator.attributeToInteger(configuration, "count");

        return this;
    }
}
