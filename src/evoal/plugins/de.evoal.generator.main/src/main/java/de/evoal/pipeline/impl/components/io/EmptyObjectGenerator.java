package de.evoal.pipeline.impl.components.io;

import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineSource;

/**
 * The source {@code empty}: an endless stream of empty rows of the pipeline space, the source of
 *   {@code write ... with n samples}.
 */
@Slf4j
@Dependent
@Named("de.evoal.pipeline.io.empty")
public class EmptyObjectGenerator extends PipelineComponentImpl implements PipelineSource {
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        return object;
    }

    @Override
    public @NonNull Stream<@NonNull TypedEObject> toStream() {
        return Stream.generate(getPipelineSpace()::newEObject);
    }
}
