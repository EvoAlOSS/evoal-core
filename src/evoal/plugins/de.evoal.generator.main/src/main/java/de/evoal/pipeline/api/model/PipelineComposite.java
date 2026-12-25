package de.evoal.pipeline.api.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.ecore.misc.SpaceHelper;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * A composite component that contains an arbitrary number of children.
 *   Corresponds to an inner node in the pipeline component tree.
 */
@Slf4j
public final class PipelineComposite implements PipelineComponent {
    /**
     * List of children to execute.
     */
    private final List<PipelineComponent> children = new ArrayList<>();

    /**
     * @param children The children, in the order in which they are applied.
     */
    public PipelineComposite(final @NonNull Collection<PipelineComponent> children) {
        this.children.addAll(children);
    }

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        children.forEach(c -> c.apply(object));

        return object;
    }

    /**
     * Closes every child, also after one of them threw.
     *
     * @throws RuntimeException the exception of the first child that threw, with those of the later ones as
     *   suppressed.
     */
    @Override
    public void close() {
        RuntimeException failure = null;
        for(final PipelineComponent child : children) {
            try {
                child.close();
            } catch(final RuntimeException e) {
                if(failure == null) {
                    failure = e;
                } else {
                    failure.addSuppressed(e);
                }
            }
        }

        if(failure != null) {
            throw failure;
        }
    }

    /**
     * @return The first component behind empty composites, or empty if there is none.
     */
    @Override
    public Optional<PipelineComponent> first() {
        return children.stream()
                       .map(PipelineComponent::first)
                       .flatMap(Optional::stream)
                       .findFirst();
    }

    /**
     * @return A collection of all child components.
     */
    public @NonNull Collection<PipelineComponent> getChildren() {
        return Collections.unmodifiableList(children);
    }

    /**
     * A composite has no space of its own: its children read and write the space of their pipeline, and every
     *   caller asks the space of a component, never of a composite.
     *
     * @throws UnsupportedOperationException always.
     */
    @Override
    public @NonNull Space getPipelineSpace() {
        throw new UnsupportedOperationException("A composite of pipeline components has no space of its own.");
    }

    @Override
    public @NonNull Space getReads() {
        return SpaceHelper.fromFeatureStream(
                children.stream()
                        .flatMap(c -> c.getReads().stream())
        );
    }

    @Override
    public @NonNull Space getWrites() {
        return SpaceHelper.fromFeatureStream(
                children.stream()
                        .flatMap(c -> c.getWrites().stream())
        );
    }

    /**
     * {@inheritDoc}
     * <p>
     * A composite is thread-safe iff all its children are.
     */
    @Override
    public boolean isThreadSafe() {
        return children.stream().allMatch(PipelineComponent::isThreadSafe);
    }

    /**
     * @param children The children, in the order in which they are applied.
     * @return A composite of the children.
     */
    public static PipelineComposite of(final @NonNull Collection<PipelineComponent> children) {
        return new PipelineComposite(children);
    }

    @Override
    public PipelineComponent setContext(@NonNull InterpreterState context) {
        children.forEach(c -> c.setContext(context));

        return this;
    }
}
