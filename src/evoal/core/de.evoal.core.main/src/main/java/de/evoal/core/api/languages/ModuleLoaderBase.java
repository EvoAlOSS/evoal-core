package de.evoal.core.api.languages;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.language.api.ExportedModels;
import de.evoal.core.language.main.EvoalLang;
import de.evoal.core.language.main.EvoalLangException;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.main.language.EvoalLangOfRun;

/**
 * Loads a configuration file with the files that it imports, as the command-line tool {@code evoal-lang}
 *   exports them ({@link EvoalLang}, {@link ExportedModels}): the tool checks the syntax, the names and the
 *   checks of the languages and prints the errors and warnings of all files on the standard error, as in
 *   the editor. A configuration with an error ends EvoAl with the exit code 3, a missing Node.js or a failure
 *   of the tool with the exit code 1. The loaded models are recorded in the provenance of the run and kept
 *   for the DL modules that the run loads by name ({@link DefinitionModules}).
 * <p>
 * The entry point of an application loads its configuration file with the overrides of the command line
 *   ({@link #load(String, List)}, {@link Overrides}), which the tool applies to the text of the file before its
 *   checks. Every other load passes none, and the loader reads nothing about overrides from the blackboard. A load
 *   with overrides records them on the blackboard as applied ({@value CoreBlackboardEntries#APPLIED_OVERRIDES}), for
 *   the provenance of the run.
 *
 * @param <T> The type of the module of the configuration file.
 */
@Slf4j
public abstract class ModuleLoaderBase<T extends EObject> {
    /**
     * The exit code of EvoAl for a configuration with an error.
     */
    public static final int INVALID_CONFIGURATION = 3;

    /**
     * The exit code of EvoAl for a failure of {@code evoal-lang}.
     */
    public static final int TOOL_FAILURE = 1;

    @Inject
    protected Blackboard board;

    @Inject
    DefinitionModules definitionModules;

    /**
     * The tool, {@code null} for the tool of the run ({@link EvoalLangOfRun#get()}).
     */
    EvoalLang tool;

    /**
     * @param overrides The overrides of values of the file, in their order.
     * @return The resources of the file and its imports, the imports first and the file last.
     */
    private List<Resource> export(final Path file, final List<String> overrides) {
        final EvoalLang evoalLang = tool == null ? EvoalLangOfRun.get() : tool;
        try {
            final String nodeVersion = evoalLang.nodeVersion();
            RunRecord.current().setNodeVersion(nodeVersion);
            final String searchPath = board == null ? null : board.getOrNull(CoreBlackboardEntries.SEARCH_PATH);
            final List<String> entries = EvoalLang.entriesOf(searchPath);
            try(EvoalLang.Export export = evoalLang.export(Optional.of(file), List.of(), entries, overrides)) {
                print(export);
                if(!export.isValid()) {
                    log.error("An error was found while validating '{}'. Please fix the shown errors and rerun EvoAl.",
                              file);
                    throw new EvoAlShutDownException(INVALID_CONFIGURATION);
                }

                return readExport(file, export);
            }
        } catch(final EvoalLangException e) {
            throw toolFailure(e);
        }
    }

    /**
     * Loads a configuration file with the files that it imports, see the class.
     *
     * @param filename The path of the configuration file, relative to the working folder or absolute.
     * @return The module of the file.
     * @throws IllegalArgumentException If the file does not exist, is no file or cannot be read.
     * @throws EvoAlShutDownException With the exit code {@value #INVALID_CONFIGURATION} if a file has an error,
     *   or {@value #TOOL_FAILURE} if Node.js is missing, the tool fails or its export cannot be read.
     */
    public T load(final String filename) {
        return load(filename, List.of());
    }

    /**
     * Loads a configuration file with the files that it imports, after the overrides changed values of the file,
     *   see the class. The tool checks the overrides with the file: an override that cannot be applied is an error
     *   of the configuration. After a load without errors, the overrides are the applied ones
     *   ({@value CoreBlackboardEntries#APPLIED_OVERRIDES}), unless there are none.
     *
     * @param filename The path of the configuration file, relative to the working folder or absolute.
     * @param overrides The overrides of values of the file in their order, e.g.
     *   {@code /algorithm/'size-of-population' := 40}, see {@link Overrides#of}.
     * @return The module of the file, with the overridden values.
     * @throws IllegalArgumentException If the file does not exist, is no file or cannot be read.
     * @throws EvoAlShutDownException With the exit code {@value #INVALID_CONFIGURATION} if a file or an override has
     *   an error, or {@value #TOOL_FAILURE} if Node.js is missing, the tool fails or its export cannot be read.
     */
    public T load(final String filename, final @NonNull List<String> overrides) {
        final String workingFolder = new File(".").getAbsolutePath();
        log.info("Loading DSL configuration from file '{}' in '{}'.", filename, workingFolder);

        final File configurationFile = new File(filename);
        if(!configurationFile.exists()) {
            throw new IllegalArgumentException("The configuration file '" + filename + "' does not exist.");
        }

        if(!configurationFile.isFile()) {
            throw new IllegalArgumentException("The configuration file '" + filename + "' is not a file.");
        }

        if(!configurationFile.canRead()) {
            throw new IllegalArgumentException("The configuration file '" + filename + "' cannot be read.");
        }

        final Path file = configurationFile.toPath();

        return read(file, overrides);
    }

    /**
     * @param modelURI The {@code file:} URI of the configuration file.
     * @return The module of the file, see {@link #load(String)}.
     * @throws IllegalArgumentException If the URI names no file.
     */
    public T load(final URI modelURI) {
        log.info("Loading DSL configuration from URI '{}'.", modelURI);

        if(!modelURI.isFile()) {
            throw new IllegalArgumentException("Cannot read the configuration '" + modelURI + "': only files are "
                                               + "read by URI, DL modules by name (DefinitionModules).");
        }

        final String filename = modelURI.toFileString();

        return load(filename);
    }

    /**
     * Prints the standard error and the messages of the tool on the standard error, as the tool prints them.
     */
    static void print(final EvoalLang.Export export) {
        if(!export.errorOutput().isBlank()) {
            System.err.print(export.errorOutput());
        }

        export.messages().forEach(System.err::println);
    }

    /**
     * Exports the configuration file with its imports and returns the module.
     *
     * @param file The configuration file.
     * @param overrides The overrides of values of the file, in their order.
     * @return The module of the configuration file.
     * @throws EvoAlShutDownException With the exit code {@value #INVALID_CONFIGURATION} if a file has an error,
     *   or {@value #TOOL_FAILURE} if Node.js is missing, the tool fails or its export cannot be read.
     */
    private T read(final Path file, final List<String> overrides) {
        log.debug("Reading model file {}.", file);

        final List<Resource> resources = export(file, overrides);
        final Resource root = resources.getLast();
        recordApplied(overrides);

        // the files of the configuration (with their imports) belong to the provenance of the run
        final RunRecord record = RunRecord.current();
        resources.stream()
                 .map(Resource::getURI)
                 .forEach(record::configuration);

        if(definitionModules != null) {
            definitionModules.addConfiguration(resources);
        }

        return toModule(root);
    }

    /**
     * Reads the models of the export of a configuration file.
     *
     * @param file The configuration file.
     * @return The resources of the file and its imports, the imports first and the file last.
     * @throws EvoAlShutDownException With the exit code {@value #TOOL_FAILURE} if the export cannot be read,
     *   see {@link #unreadableExport(String, IllegalArgumentException)}.
     */
    private static List<Resource> readExport(final Path file, final EvoalLang.Export export) {
        final Path folder = export.folder();
        try {
            return ExportedModels.read(folder);
        } catch(final IllegalArgumentException e) {
            final String exported = "the configuration file '" + file + "'";

            throw unreadableExport(exported, e);
        }
    }

    /**
     * Records the overrides of a load without errors on the blackboard, as {@link #load(String, List)} says. Nothing is
     *   recorded without overrides or without a blackboard, e.g. in a test.
     */
    private void recordApplied(final List<String> overrides) {
        if(board == null || overrides.isEmpty()) {
            return;
        }

        final List<String> applied = List.copyOf(overrides);
        board.bind(CoreBlackboardEntries.APPLIED_OVERRIDES, applied);
    }

    /**
     * Extracts the module from the resource.
     *
     * @param resource The loaded resource.
     * @return The root module.
     */
    protected abstract T toModule(final Resource resource);

    /**
     * Prints the message of a failure of {@code evoal-lang} on the standard error, as {@code evoal-lang.sh}
     *   prints it, without a stack trace.
     *
     * @param failure The failure, e.g. a missing Node.js.
     * @return The exception that ends EvoAl with the exit code {@value #TOOL_FAILURE}.
     */
    static EvoAlShutDownException toolFailure(final EvoalLangException failure) {
        System.err.println(failure.getMessage());

        return new EvoAlShutDownException(TOOL_FAILURE);
    }

    /**
     * Prints the message of an export of {@code evoal-lang} that cannot be read on the standard error, without
     *   a stack trace. It is a failure of the tool, e.g. since the export has another version of the format, a
     *   model cannot be read or it refers to an object that is in no model.
     *
     * @param exported What the tool exported, e.g. {@code the configuration file 'search.ol'}.
     * @param cause The failure of {@link ExportedModels}.
     * @return The exception that ends EvoAl with the exit code {@value #TOOL_FAILURE}.
     */
    static EvoAlShutDownException unreadableExport(final String exported, final IllegalArgumentException cause) {
        final String message = "The export of " + exported + " cannot be read: " + cause.getMessage();
        final EvoalLangException failure = new EvoalLangException(message, cause);

        return toolFailure(failure);
    }
}
