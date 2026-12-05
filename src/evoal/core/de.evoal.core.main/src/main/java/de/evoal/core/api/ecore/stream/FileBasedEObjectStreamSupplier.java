package de.evoal.core.api.ecore.stream;

import java.io.File;
import java.util.Collections;

import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.Space;

import de.evoal.core.api.ecore.io.EObjectIOFactory;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.utils.EvoalIOException;

/**
 * Reads all objects of a data file once, with the reader for the file's extension, and supplies
 *   them as a stream.
 * <p>
 * A file that cannot be read ends the run: a missing or unreadable file, a column that the space
 *   needs but the file lacks, and a value that cannot be read throw an
 *   {@link IllegalArgumentException} that names the file. The data are never cut off silently.
 */
@Slf4j
public class FileBasedEObjectStreamSupplier extends ListBasedEObjectStreamSupplier {
    /**
     * Reads the objects of the file with the reader for its extension.
     *
     * @param filename The file to read.
     * @param specification The space of the objects.
     *
     * @throws IllegalArgumentException if the file does not exist or cannot be read, naming the
     *   file and the reason. An {@code IOException} of the reader is kept as the cause.
     */
    public FileBasedEObjectStreamSupplier(final File filename, final Space specification) {
        this(filename, specification, EObjectIOFactory::reader);
    }

    /**
     * Reads the objects of the file with the reader that the factory opens.
     */
    FileBasedEObjectStreamSupplier(final File filename, final Space specification, final ReaderFactory factory) {
        super(Collections.emptyList());
        log.info("Creating EObject stream from {} with specification {}.", filename, specification);

        requireReadable(filename);

        try(final EObjectReader reader = factory.open(filename, specification)) {
            while(reader.hasNext()) {
                objects.add(reader.next());
            }
        } catch(final Exception e) {
            final File absolute = filename.getAbsoluteFile();
            final String reason = e.getMessage();
            throw new IllegalArgumentException("The data file '" + absolute + "' cannot be read: " + reason, e);
        }

        final int count = objects.size();
        log.info("Read {} objects from {}.", count, filename);
    }

    /**
     * @throws IllegalArgumentException if the file does not exist, is a directory or cannot be
     *   read.
     */
    private static void requireReadable(final File filename) {
        final File absolute = filename.getAbsoluteFile();

        if(!filename.exists()) {
            throw new IllegalArgumentException("The data file '" + absolute + "' does not exist.");
        }

        if(filename.isDirectory()) {
            throw new IllegalArgumentException("The data file '" + absolute + "' is a directory.");
        }

        if(!filename.canRead()) {
            throw new IllegalArgumentException("The data file '" + absolute + "' cannot be read.");
        }
    }

    /**
     * Opens a reader for a file.
     */
    @FunctionalInterface
    interface ReaderFactory {
        /**
         * @return A reader of the file, initialised with the space.
         */
        EObjectReader open(File file, Space specification) throws EvoalIOException;
    }
}
