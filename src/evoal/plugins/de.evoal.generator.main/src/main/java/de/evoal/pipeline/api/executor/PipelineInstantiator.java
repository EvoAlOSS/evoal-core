package de.evoal.pipeline.api.executor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.utils.Requirements;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineStep;
import de.evoal.models.v202704.pipeline.Step;

import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.api.model.PipelineSource;

/**
 * Converts pipelines and steps into an executable composite. The components are created and initialised one after
 *   the other, and a component may open a file in its {@code init}. If a component cannot be created, the components
 *   created before it are closed before the exception is passed on, so that their files are closed.
 */
@Slf4j
public class PipelineInstantiator {
    /**
     * The pipeline space.
     */
    private final Space space;

    /**
     * The variables that the file names of the steps can use.
     */
    private final InterpreterState variables;

    /**
     * @param space The pipeline space.
     * @param variables The state with the variables of the program. The components get it before
     *   their {@code init}, since they open their files there.
     */
    public PipelineInstantiator(final @NonNull Space space, final @NonNull InterpreterState variables) {
        this.space = space;
        this.variables = variables;
    }

    /**
     * Closes the components after a failure. An exception of a close is added to the failure as suppressed, so that
     *   it does not hide it.
     */
    private static void closeAfterFailure(final List<PipelineComponent> components, final RuntimeException failure) {
        try {
            PipelineComposite.of(components)
                             .close();
        } catch(final RuntimeException e) {
            failure.addSuppressed(e);
        }
    }

    /**
     * Creates a component for each element, in their order. If one cannot be created, the ones before it are closed.
     */
    private static <T> List<PipelineComponent> createAll(final List<T> elements,
                                                         final Function<T, PipelineComponent> create) {
        final List<PipelineComponent> components = new ArrayList<>();
        try {
            for(final T element : elements) {
                final PipelineComponent component = create.apply(element);
                components.add(component);
            }
        } catch(final RuntimeException e) {
            closeAfterFailure(components, e);
            throw e;
        }

        return components;
    }

    /**
     * Converts the list into a composite that contains each converted pipeline
     *   definition as a child.
     *
     * @param steps List of steps to combine into a single executable pipeline.
     * @return An executable pipeline
     * @throws IllegalArgumentException if the first component is no source, after the components are closed.
     * @throws IllegalStateException if a component cannot be initialised, after the components created before it
     *   are closed.
     */
    public PipelineComposite definitionsToComposite(final @NonNull List<PipelineDefinition> steps) {
        log.info("Converting {} steps into a composite.", steps.size());

        final List<PipelineComponent> components = createAll(steps, this::definitionToComposite);
        final PipelineComposite result = new PipelineComposite(components);
        final Optional<PipelineComponent> firstComponent = result.first();

        // an empty pipeline has no first component
        final boolean startsWithSource = firstComponent.map(PipelineSource.class::isInstance)
                                                       .orElse(true);
        try {
            Requirements.requireTrue(startsWithSource, "First pipeline component is not a valid source.");
        } catch(final IllegalArgumentException e) {
            closeAfterFailure(components, e);
            throw e;
        }

        return result;
    }

    /**
     * Converts the pipeline definition into a composite.
     *
     * @param definition The definition to combine into a single executable pipeline.
     * @return An executable pipeline
     */
    private PipelineComposite definitionToComposite(final @NonNull PipelineDefinition definition) {
        log.info("Converting definition '{}' into a composite.", definition.getName());

        return stepsToComposite(definition.getSteps());
    }

    /**
     * Converts the list into a composite that contains each converted pipeline
     *   definition as a child.
     *
     * @param steps List of steps to combine into a single executable pipeline.
     * @return An executable pipeline
     * @throws IllegalStateException if a component cannot be initialised, after the components created before it
     *   are closed.
     */
    public PipelineComposite stepsToComposite(final @NonNull List<Step> steps) {
        log.info("Converting {} steps into a composite.", steps.size());

        final List<PipelineComponent> components = createAll(steps, this::toComponent);

        return new PipelineComposite(components);
    }

    /**
     * Converting a step into a component, a single executable element of the pipeline.
     *
     * @param step The step to instantiate.
     * @return The instantiated component.
     */
    private PipelineComponent toComponent(final Step step) {
        if(step instanceof ConcreteStep concrete) {
            log.info("Instantiating component {}", concrete.getConfiguration().eClass().getName());

            final Space inputSpace = space.subSpace(concrete.getReads());
            final Space outputSpace = space.subSpace(concrete.getWrites());

            return BeanFactory.createComponent(PipelineComponentImpl.class, concrete.getConfiguration(), component -> {
                component.setFeatures(space, inputSpace, outputSpace);
                component.setVariables(variables);
            });
        } else if(step instanceof PipelineStep pipeline) {
            return definitionToComposite(pipeline.getDefinition());
        } else {
            throw new IllegalArgumentException("Unsupported step type: " + step.eClass().getName());
        }
    }
}
