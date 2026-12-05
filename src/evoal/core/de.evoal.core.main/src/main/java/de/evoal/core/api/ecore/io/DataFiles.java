package de.evoal.core.api.ecore.io;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import de.evoal.core.api.utils.EvoalIOException;

/**
 * The names and streams of data files. The extension of a file names its format, e.g.
 *   {@code data.csv}, in any case. A further extension {@code .gz} compresses the file with
 *   GZIP, e.g. {@code data.csv.gz}. The readers and writers open their files through
 *   {@link #newInputStream(File)} and {@link #newOutputStream(File)}, so that every format can
 *   be compressed.
 */
public final class DataFiles {
    /**
     * The extension of a compressed file, in lower case.
     */
    public static final String COMPRESSED = ".gz";

    private DataFiles() {
    }

    /**
     * @param file A data file.
     * @return The format of the file, the extension of its name before a {@value #COMPRESSED},
     *   in lower case, e.g. {@code csv} for {@code Data.CSV.gz}.
     * @throws EvoalIOException if the name has no such extension, e.g. {@code data} or
     *   {@code data.gz}.
     */
    public static String formatOf(final File file) throws EvoalIOException {
        final String name = uncompressedName(file);
        final int dot = name.lastIndexOf('.');
        final boolean noExtension = dot < 0 || dot == name.length() - 1;

        if(noExtension) {
            throw new EvoalIOException("The name of the data file " + file + " has no extension that names its"
                                       + " format, such as .json, .csv or .arff, optionally followed by .gz.");
        }

        final String extension = name.substring(dot + 1);

        return extension.toLowerCase(Locale.ROOT);
    }

    /**
     * @param file A data file.
     * @return Whether the name of the file ends with {@value #COMPRESSED}, in any case.
     */
    public static boolean isCompressed(final File file) {
        final String name = file.getName();

        return name.toLowerCase(Locale.ROOT)
                   .endsWith(COMPRESSED);
    }

    /**
     * Opens a data file for reading, decompressing a compressed file.
     *
     * @param file The file to read.
     * @return The buffered stream of the content.
     * @throws IOException if the file cannot be opened, e.g. a
     *   {@link java.nio.file.NoSuchFileException} for a missing file.
     */
    public static InputStream newInputStream(final File file) throws IOException {
        final Path path = file.toPath();
        final InputStream fileStream = Files.newInputStream(path);
        final InputStream input = new BufferedInputStream(fileStream);

        try {
            return isCompressed(file) ? new GZIPInputStream(input) : input;
        } catch(final IOException e) {
            input.close();
            throw e;
        }
    }

    /**
     * Opens a data file for writing, compressing a file whose name ends with
     *   {@value #COMPRESSED}. The file is created or replaced.
     *
     * @param file The file to write.
     * @return The buffered stream of the content. Closing it finishes the compression.
     * @throws IOException if the file cannot be opened.
     */
    public static OutputStream newOutputStream(final File file) throws IOException {
        final Path path = file.toPath();
        final OutputStream fileStream = Files.newOutputStream(path);
        final OutputStream output = new BufferedOutputStream(fileStream);

        try {
            return isCompressed(file) ? new GZIPOutputStream(output) : output;
        } catch(final IOException e) {
            output.close();
            throw e;
        }
    }

    /**
     * @param file A data file.
     * @return The name of the file without the extension of its compression, if it has one.
     */
    public static String uncompressedName(final File file) {
        final String name = file.getName();

        return isCompressed(file) ? name.substring(0, name.length() - COMPRESSED.length()) : name;
    }
}
