package de.evoal.pipeline.api.model;

import de.evoal.core.api.interpreter.InterpreterState;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.core.api.ecore.misc.SpaceHelper;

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

    public PipelineComposite(final @NonNull Collection<PipelineComponent> children) {
        this.children.addAll(children);
    }

    @Override
    public @NonNull TypedEObject apply(@NonNull TypedEObject object) {
        children.forEach(c -> c.apply(object));

        return object;
    }

    @Override
    public void close() {
        children.forEach(PipelineComponent::close);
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

    @Override
    public PipelineComponent setContext(@NonNull InterpreterState context) {
        children.forEach(c -> c.setContext(context));

        return this;
    }

    public static PipelineComposite of(final @NonNull Collection<PipelineComponent> children) {
        return new PipelineComposite(children);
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
}
