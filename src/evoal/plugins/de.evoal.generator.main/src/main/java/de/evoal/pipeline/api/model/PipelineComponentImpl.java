package de.evoal.pipeline.api.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.values.FileNameVariables;

/**
 * Abstract implementation of a pipeline component (an actual component of the
 *   pipeline).
 */
@Getter
public abstract class PipelineComponentImpl implements PipelineComponent, EvoalComponent<PipelineComponentImpl> {

    /**
     * Context of the pipeline component.
     */
    private InterpreterState context;

    /**
     * The space of the entire pipeline.
     */
    private Space pipelineSpace;

    /**
     * The subspace read by this component.
     */
    private Space reads;

    /**
     * The variables of the program that file names can use ({@link #resolveFileName(String)}).
     */
    @Getter(AccessLevel.NONE)
    private InterpreterState variables = new InterpreterState();

    /**
     * The subspace written by the component.
     */
    private Space writes;

    @Override
    public PipelineComponent setContext(final @NonNull InterpreterState context) {
        this.context = context;

        return this;
    }

    /**
     * Sets the spaces of the component before {@code init}.
     *
     * @param pipeline The space of the entire pipeline.
     * @param reads The subspace that the component reads.
     * @param writes The subspace that the component writes.
     */
    public void setFeatures(final Space pipeline, final Space reads, final Space writes) {
        this.pipelineSpace = pipeline;
        this.reads = reads;
        this.writes = writes;
    }

    /**
     * Hands over the variables of the program before {@code init}, since components open their files
     *   there. The {@linkplain #setContext context} of the pipeline comes after {@code init}.
     *
     * @param variables The state with the variables.
     */
    public void setVariables(final @NonNull InterpreterState variables) {
        this.variables = variables;
    }

    /**
     * Replaces the variables in a file name of the configuration (see {@link FileNameVariables}).
     *
     * @param fileName The configured file name, e.g. {@code output/data-${i:2}.csv}.
     * @return The name of the file.
     * @throws InitializationException if the file name uses an unknown variable or one whose value cannot
     *   be a part of a file name.
     */
    protected String resolveFileName(final @NonNull String fileName) throws InitializationException {
        try {
            return FileNameVariables.resolve(fileName, variables);
        } catch(final IllegalArgumentException e) {
            throw new InitializationException(e.getMessage(), e);
        }
    }

    /**
     * By default, we assume that no close operation is necessary.
     */
    @Override
    public void close() {
    }
}
