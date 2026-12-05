package de.evoal.core.api.ecore.io;

import java.io.File;
import java.nio.file.Path;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.models.core.ecore.Space;

/**
 * Creates the {@link EObjectReader} and {@link EObjectWriter} of a data file. The format of the
 *   file ({@link DataFiles#formatOf(File)}) names the bean, {@code <format>-eObject-reader} or
 *   {@code <format>-eObject-writer}. The extension is case-insensitive, and a compressed file
 *   ({@code .gz}) has the bean of the format before it.
 */
public final class EObjectIOFactory {
    private EObjectIOFactory() {
    }

    /**
     * Creates the reader of a data file and reports the file as an input of the run.
     *
     * @throws EvoalIOException if the name of the file names no format or the reader fails.
     */
    public static EObjectReader reader(final File filename, final Space specification) throws EvoalIOException {
        final String format = DataFiles.formatOf(filename);
        final String name = format + "-eObject-reader";
        final Path path = filename.toPath();
        RunRecord.current().input(path);

        final EObjectReader reader = BeanFactory.create(name, EObjectReader.class);

        return reader.init(filename, specification);
    }

    /**
     * Creates the writer of a data file and reports the file as an output of the run.
     *
     * @throws EvoalIOException if the name of the file names no format or the writer fails.
     */
    public static EObjectWriter writer(final File filename, final Space specification) throws EvoalIOException {
        final String format = DataFiles.formatOf(filename);
        final String name = format + "-eObject-writer";
        final Path path = filename.toPath();
        RunRecord.current().output(path);

        final EObjectWriter writer = BeanFactory.create(name, EObjectWriter.class);

        return writer.init(filename, specification);
    }
}
