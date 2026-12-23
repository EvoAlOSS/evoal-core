package de.evoal.pipeline.impl.components.io;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.io.EObjectIOFactory;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineSink;
import de.evoal.pipeline.api.model.StructuredData;
import de.evoal.pipeline.api.split.SplitPart;
import de.evoal.pipeline.api.split.SplitScheme;

/**
 * Divides the rows among several files (DL type {@code 'split-writer'}): it keeps the rows and, when the stream has
 *   ended, lets its {@link SplitScheme} assign every row to a file and writes the files, each with the features of
 *   the step's {@code reads} in their order and the rows in the order of the stream. A file is created only after
 *   the assignment, so an error of the split stops the run before a file exists. A file without rows has only its
 *   header, with a warning.
 */
@Slf4j
@Dependent
@Named("de.evoal.pipeline.io.split-writer")
public class SplitWriter extends PipelineComponentImpl implements PipelineSink {
    /**
     * The tolerance of the sum of the shares.
     */
    static final double TOLERANCE = 1e-9;

    /**
     * The rows of the stream, in their order.
     */
    private final List<TypedEObject> rows = new ArrayList<>();

    /**
     * The scheme that assigns the rows to the files.
     */
    private SplitScheme scheme;

    /**
     * The files and their shares, in the order of the targets.
     */
    private final List<Target> targets = new ArrayList<>();

    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        rows.add(object);

        return object;
    }

    /**
     * @return The names of the files for messages, e.g. {@code 'a.csv' and 'b.csv'}.
     */
    private String fileNames() {
        final List<String> names = targets.stream()
                                          .map(target -> "'" + target.filename() + "'")
                                          .toList();

        return String.join(" and ", names);
    }

    /**
     * Reads the targets and creates the scheme. No file is created yet.
     *
     * @throws InitializationException if the step reads no features or structured data, a file name uses an
     *   unknown variable, a share is no number in (0, 1], the shares do not add up to 1, or two targets are the
     *   same file after their variables.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final Space reads = getReads();
        if(reads == null || reads.isEmpty()) {
            throw new InitializationException("'split-writer' writes the features of its 'reads'. Add reads [...] to "
                                              + "the step.");
        }

        final List<String> models = StructuredData.namesIn(reads);
        if(!models.isEmpty()) {
            final String message = StructuredData.messageFor("'split-writer' cannot write", models,
                                                             "Remove it from the 'reads' of the step.");
            throw new InitializationException(message);
        }

        readTargets(configuration);
        requireShares();
        requireDistinctFiles();

        final EObject schemeConfiguration = (EObject) valueOf(configuration, "scheme");
        scheme = BeanFactory.createComponent(SplitScheme.class, schemeConfiguration);

        return this;
    }

    /**
     * Reads the targets: the file names with their variables replaced, and the shares.
     *
     * @throws InitializationException if a file name uses an unknown variable.
     */
    private void readTargets(final EObject configuration) throws InitializationException {
        final List<?> configured = (List<?>) valueOf(configuration, "targets");
        for(final Object element : configured) {
            final EObject target = (EObject) element;
            final String configuredName = (String) valueOf(target, "filename");
            final String filename = resolveFileName(configuredName);
            final Object share = valueOf(target, "share");
            final double value = NumericConversions.toDouble(share);
            targets.add(new Target(configuredName, filename, value));
        }
    }

    /**
     * @throws InitializationException if two targets are the same file. Names that differ only in case are the same
     *   file, as on the default file systems of macOS and Windows.
     */
    private void requireDistinctFiles() throws InitializationException {
        final Map<String, Integer> files = new HashMap<>();
        for(int index = 0; index < targets.size(); ++index) {
            final Target target = targets.get(index);
            final Path path = Path.of(target.filename())
                                  .toAbsolutePath()
                                  .normalize();
            final String key = path.toString()
                                   .toLowerCase(Locale.ROOT);
            final Integer other = files.putIfAbsent(key, index);
            if(other != null) {
                final Target first = targets.get(other);
                throw new InitializationException("The targets " + (other + 1) + " and " + (index + 1) + " of "
                                                  + "'split-writer' are both the file '" + target.filename()
                                                  + "' (\"" + first.configuredName() + "\" and \""
                                                  + target.configuredName() + "\"). Every target needs a file of "
                                                  + "its own.");
            }
        }
    }

    /**
     * @throws InitializationException if a share is no number in (0, 1] or the shares do not add up to 1 within
     *   {@value #TOLERANCE}. The shares may come from loop variables, so only the run knows them.
     */
    private void requireShares() throws InitializationException {
        double sum = 0;
        for(final Target target : targets) {
            final double share = target.share();
            final boolean isInRange = share > 0 && share <= 1;
            if(!isInRange) {
                throw new InitializationException("The share of the file '" + target.filename() + "' has to be a "
                                                  + "number in (0, 1], but it is '" + share + "'.");
            }

            sum += share;
        }

        if(Math.abs(sum - 1) > TOLERANCE) {
            final List<String> shares = targets.stream()
                                               .map(target -> "'" + target.filename() + "' (" + target.share() + ")")
                                               .toList();
            final String files = String.join(" and ", shares);
            throw new InitializationException("The shares of the files " + files + " add up to " + sum + ", but they "
                                              + "have to add up to 1.");
        }
    }

    /**
     * Assigns the rows to the files and writes them.
     *
     * @throws IllegalArgumentException if the scheme cannot assign the rows, before a file is created.
     * @throws IllegalStateException if a file cannot be written.
     */
    @Override
    public void streamEnded() {
        final List<SplitPart> parts = targets.stream()
                                             .map(Target::toPart)
                                             .toList();
        final int[] assignment;
        try {
            assignment = scheme.assign(rows, parts);
        } catch(final IllegalArgumentException e) {
            final String message = "The rows cannot be divided among the files " + fileNames() + ": "
                                   + e.getMessage();
            throw new IllegalArgumentException(message, e);
        }

        for(int index = 0; index < targets.size(); ++index) {
            write(index, assignment);
        }

        rows.clear();
    }

    /**
     * @return The value of the attribute of the configuration.
     */
    private static Object valueOf(final EObject configuration, final String attribute) {
        final EStructuralFeature feature = configuration.eClass()
                                                        .getEStructuralFeature(attribute);

        return configuration.eGet(feature);
    }

    /**
     * Writes the rows of the target to its file.
     */
    private void write(final int index, final int[] assignment) {
        final Target target = targets.get(index);
        final File file = new File(target.filename()).getAbsoluteFile();
        file.getParentFile()
            .mkdirs();
        log.info("Writing data to {}", file);

        long written = 0;
        try(EObjectWriter writer = EObjectIOFactory.writer(file, getReads())) {
            for(int row = 0; row < rows.size(); ++row) {
                if(assignment[row] == index) {
                    final TypedEObject object = rows.get(row);
                    writer.add(object);
                    ++written;
                }
            }
        } catch(final Exception e) {
            throw new IllegalStateException("Failed to write " + file + ".", e);
        }

        if(written == 0) {
            log.warn("The file '{}' gets no row, so it has only its header.", target.filename());
        } else {
            log.info("Wrote {} rows to {}.", written, file);
        }
    }

    /**
     * A file of the split.
     *
     * @param configuredName The file name with its variables.
     * @param filename The name of the file.
     * @param share Its share of the rows.
     */
    private record Target(String configuredName, String filename, double share) {
        /**
         * @return The part of the split, named by its file.
         */
        SplitPart toPart() {
            final String description = "the file '" + filename + "'";

            return new SplitPart(description, share);
        }
    }
}
