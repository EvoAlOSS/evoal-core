package de.evoal.core.arff.io;

import de.evoal.core.api.utils.EvoalIOException;
import weka.core.Instances;
import weka.core.converters.ArffLoader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;

/**
 * Reads ARFF files with Weka's {@link ArffLoader}.
 * <p>
 * EvoAl opens the file itself and gives Weka the stream. Weka's {@code setFile} replaces
 *   {@code ${...}} in a path with environment values, falls back to a resource of the same name
 *   on the classpath and, for a missing file, reports only that no source has been specified.
 *   Weka's {@code ConverterUtils.DataSource} returns {@code null} for a file it cannot parse.
 */
public final class ArffFiles {
    private ArffFiles() {
    }

    /**
     * Reads the header and all rows of an ARFF file.
     *
     * @param file The ARFF file.
     * @return The attributes and rows of the file.
     * @throws EvoalIOException if the file does not exist, cannot be read or is no valid ARFF file.
     *   The message names the file and, for a parse error, Weka's message with the line.
     */
    public static Instances read(final File file) throws EvoalIOException {
        try(final InputStream input = Files.newInputStream(file.toPath())) {
            final ArffLoader loader = new ArffLoader();
            loader.setSource(input);

            return loader.getDataSet();
        } catch(final NoSuchFileException e) {
            throw new EvoalIOException("There is no ARFF file " + file + ".", e);
        } catch(final IOException e) {
            throw new EvoalIOException("Failed to read the ARFF file " + file + ": " + e.getMessage(), e);
        }
    }
}
