package de.evoal.pipeline.impl.components.io;

import java.io.File;
import java.util.List;
import java.util.Optional;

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
import de.evoal.pipeline.api.model.PipelineSink;
import de.evoal.pipeline.api.model.StructuredData;

/**
 * The step {@code writer}: writes the read data of every row to a file, whose extension selects the format. As a
 *   sink it closes the file when the stream ends. A file that is still open at {@link #close()} belongs to a run
 *   that failed: it keeps the rows written before, and the writer logs a warning with the file and their number.
 */
@Dependent
@Slf4j
@Named("de.evoal.pipeline.io.writer")
public class Writer extends PipelineComponentImpl implements PipelineSink {
    /**
     * The file, set when it is opened.
     */
    private File file;

    @Inject
    private AttributeHelper helper;

    /**
     * The number of rows written to the file.
     */
    private long rows;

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
        if(writer == null) {
            throw new IllegalStateException("'writer' has already closed '" + file.getAbsolutePath() + "' and cannot "
                                            + "write another row.");
        }

        try {
            writer.add(object);
            ++rows;
        } catch(final EvoalIOException e) {
            throw new IllegalStateException("Failed to write a row to '" + file.getAbsolutePath() + "'.", e);
        }

        return object;
    }

    /**
     * Closes a file that is still open, which only happens after a failed run, and logs a warning with the file and
     *   the number of rows written. A writer whose file was never opened, e.g. after a failed {@code init}, or is
     *   already closed has nothing to close.
     *
     * @throws IllegalStateException if the file cannot be closed, with the exception of the file as cause.
     */
    @Override
    public void close() {
        unfinishedWarning().ifPresent(warning -> log.warn("{}", warning));
        closeFile();
    }

    private void closeFile() {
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

    /**
     * Closes the file, since the stream has ended.
     *
     * @throws IllegalStateException if the file cannot be closed, with the exception of the file as cause.
     */
    @Override
    public void streamEnded() {
        closeFile();
    }

    /**
     * @return The warning about a file that is still open, empty if the file was never opened or is closed.
     */
    Optional<String> unfinishedWarning() {
        if(writer == null) {
            return Optional.empty();
        }

        return Optional.of("The run stopped before 'writer' finished '" + file.getAbsolutePath() + "'. The file "
                           + "holds the rows written before: " + rows + ".");
    }
}
