package de.evoal.pipeline.impl.components.io;

import java.io.File;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.ecore.io.EObjectIOFactory;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.StructuredData;

/**
 * The step {@code writer}: writes the read data of every row to a file, whose extension selects the format.
 */
@Dependent
@Slf4j
@Named("de.evoal.pipeline.io.writer")
public class Writer extends PipelineComponentImpl {
    /**
     * The file, set when it is opened.
     */
    private File file;

    @Inject
    private AttributeHelper helper;

    /**
     * The writer of the file, {@code null} until the file is opened and after it is closed.
     */
    private EObjectWriter writer;

    /**
     * Writes the row to the file.
     *
     * @throws IllegalStateException if the row cannot be written, with the {@link EvoalIOException} as cause.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        try {
            writer.add(object);
        } catch(final EvoalIOException e) {
            throw new IllegalStateException("Failed to write a row to '" + file.getAbsolutePath() + "'.", e);
        }

        return object;
    }

    /**
     * Closes the file. A writer whose file was never opened, e.g. after a failed {@code init}, or is already closed
     *   has nothing to close.
     *
     * @throws IllegalStateException if the file cannot be closed, with the exception of the file as cause.
     */
    @Override
    public void close() {
        if(writer == null) {
            return;
        }

        final EObjectWriter open = writer;
        writer = null;
        try {
            open.close();
        } catch(final Exception e) {
            throw new IllegalStateException("Failed to close '" + file.getAbsolutePath() + "'.", e);
        }
    }

    /**
     * Opens the file for the features of the step's {@code reads}, in their order.
     *
     * @throws InitializationException if the step reads no features (#357) or structured data, the
     *   file name uses an unknown variable or the file cannot be opened.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final Space reads = getReads();
        if(reads == null || reads.isEmpty()) {
            throw new InitializationException("'writer' writes the features of its 'reads'. Add reads [...] to the "
                                              + "step.");
        }

        final List<String> models = StructuredData.namesIn(reads);
        if(!models.isEmpty()) {
            final String message = StructuredData.messageFor("'writer' cannot write", models,
                                                             "Remove it from the 'reads' of the step.");
            throw new InitializationException(message);
        }

        final String configuredName = helper.lookup(configuration, "filename");
        final String filename = resolveFileName(configuredName);
        file = new File(filename);

        log.info("Writing data to {}", file.getAbsolutePath());

        try {
            writer = EObjectIOFactory.writer(file, reads);
        } catch (final EvoalIOException e) {
            log.error("Failed to open {} for writing.", file.getAbsolutePath(), e);
            throw new InitializationException("Failed to open " + file.getAbsolutePath() + " for writing.", e);
        }

        return this;
    }
}
