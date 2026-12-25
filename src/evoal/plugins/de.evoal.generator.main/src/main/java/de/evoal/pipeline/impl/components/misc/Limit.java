package de.evoal.pipeline.impl.components.misc;

import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineStreamProcessor;

/**
 * The step {@code 'limit'}: passes on the first {@code count} rows, the internal step of
 *   {@code write ... with n samples}.
 */
@Dependent
@Named("de.evoal.pipeline.misc.limit")
public class Limit extends PipelineComponentImpl implements PipelineStreamProcessor {
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The number of rows passed on.
     */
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

    /**
     * @return The first {@code count} rows.
     */
    @Override
    public @NonNull Stream<@NonNull TypedEObject> process(final @NonNull Stream<@NonNull TypedEObject> rows) {
        return rows.limit(limit);
    }
}
