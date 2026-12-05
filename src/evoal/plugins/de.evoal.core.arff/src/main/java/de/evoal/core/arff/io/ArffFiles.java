package de.evoal.core.arff.io;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;

import weka.core.Instances;
import weka.core.converters.ArffLoader;

import de.evoal.core.api.ecore.io.DataFiles;
import de.evoal.core.api.utils.EvoalIOException;

/**
 * Reads ARFF files in UTF-8 with Weka's {@link ArffLoader.ArffReader}, also compressed ones
 *   ({@code .arff.gz}).
 * <p>
 * EvoAl opens the file itself and gives Weka a reader. Weka's {@code ArffLoader.setFile}
 *   replaces {@code ${...}} in a path with environment values, falls back to a resource of the
 *   same name on the classpath and, for a missing file, reports only that no source has been
 *   specified. Weka's {@code ConverterUtils.DataSource} returns {@code null} for a file it cannot
 *   parse, and {@code ArffLoader.setSource(InputStream)} reads in the platform's charset.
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
        try(final Reader reader = readerOf(file)) {
            final ArffLoader.ArffReader arff = new ArffLoader.ArffReader(reader);

            return arff.getData();
        } catch(final NoSuchFileException e) {
            throw new EvoalIOException("There is no ARFF file " + file + ".", e);
        } catch(final IOException e) {
            final String reason = e.getMessage();
            throw new EvoalIOException("Failed to read the ARFF file " + file + ": " + reason, e);
        }
    }

    /**
     * @return A buffered UTF-8 reader of the file, decompressing a {@code .gz} file.
     */
    private static Reader readerOf(final File file) throws IOException {
        final InputStream input = DataFiles.newInputStream(file);
        final Reader decoder = new InputStreamReader(input, StandardCharsets.UTF_8);

        return new BufferedReader(decoder);
    }

    /**
     * Reads only the header of an ARFF file, the attributes without rows.
     *
     * @param file The ARFF file.
     * @return The attributes of the file.
     * @throws EvoalIOException if the file does not exist, cannot be read or has no valid header.
     */
    public static Instances readStructure(final File file) throws EvoalIOException {
        try(final Reader reader = readerOf(file)) {
            final ArffLoader.ArffReader arff = new ArffLoader.ArffReader(reader, 0);

            return arff.getStructure();
        } catch(final NoSuchFileException e) {
            throw new EvoalIOException("There is no ARFF file " + file + ".", e);
        } catch(final IOException e) {
            final String reason = e.getMessage();
            throw new EvoalIOException("Failed to read the ARFF file " + file + ": " + reason, e);
        }
    }
}
