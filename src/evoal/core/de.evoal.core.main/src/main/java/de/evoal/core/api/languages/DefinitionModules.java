package de.evoal.core.api.languages;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;

import de.evoal.core.language.api.ExportedModels;
import de.evoal.core.language.main.EvoalLang;
import de.evoal.core.language.main.EvoalLangException;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.main.language.EvoalLangOfRun;

/**
 * The DL modules that a run loads by name, e.g. the module of a pipeline class of a model file, the
 *   literature of a surrogate or the definitions of the generator. The name stands for a file, as in an import
 *   of a file in the working folder, e.g. {@code de/evoal/core/math.dl} for {@code de.evoal.core.math}: the
 *   first one in the working folder, the folders of the search path, the folders of the module path and the
 *   jars of the module path. A file at the module's path in the working folder or the search path therefore
 *   wins over the jar that contains the module, as it does for an import of the configuration.
 * <p>
 * If a configuration of the run or an earlier lookup loaded this file, the module is the one of its resource,
 *   so that the objects are the same. Otherwise it comes from an export of {@code evoal-lang}
 *   ({@code --module}), which searches in the same order. A loaded module of another file is not taken, also if
 *   it declares the name. A module whose declared name is only the end of its path, e.g. {@code my/steps.dl}
 *   with {@code module steps}, is therefore found as {@code my.steps} and not as {@code steps}, e.g. for a
 *   model file, which holds the declared names. Every resource of an export is kept by the URI of its file, so
 *   a module that two lookups reach exists once. {@code evoal-lang} checks an exported module as it checks a
 *   configuration.
 * <p>
 * The modules are kept for the whole run, and several threads may look them up at the same time.
 */
@ApplicationScoped
@Slf4j
public class DefinitionModules {
    /**
     * The message of {@code evoal-lang} for a module of {@code --module} that is not found, with the name of
     *   the module. It matches the message that {@code documentsOfModules} of
     *   {@code src/languages-ts/language-node/src/cli/evoal-lang.ts} throws, whose test
     *   {@code a module that is not found is named} in {@code evoal-lang.test.ts} pins the wording with the
     *   exit code {@value EvoalLang#FAILURE}. A change of the wording there needs a change here.
     */
    private static final Pattern NOT_FOUND = Pattern.compile("The module (\\S+) of --module is not found");

    @Inject
    Blackboard board;

    /**
     * The resources of the loaded configurations and of the exports, by the URIs of their files.
     */
    private final Map<URI, Resource> bySource = new LinkedHashMap<>();

    /**
     * The resource set of the exported modules.
     */
    private final ResourceSet exports = new ResourceSetImpl();

    /**
     * The tool, {@code null} for the tool of the run ({@link EvoalLangOfRun#get()}).
     */
    EvoalLang tool;

    /**
     * Adds the resources of a configuration that the run loaded, so that their modules are found without
     *   an export. The loaders call it.
     *
     * @param resources The resources of the configuration with its imports.
     */
    public synchronized void addConfiguration(final @NonNull List<Resource> resources) {
        resources.forEach(resource -> bySource.putIfAbsent(resource.getURI(), resource));
    }

    /**
     * Exports the modules with the files that they import, and keeps the resources that are new.
     *
     * @throws IllegalArgumentException If the tool does not find a module.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#INVALID_CONFIGURATION} if a
     *   module or a file that it imports has errors, or {@value ModuleLoaderBase#TOOL_FAILURE} if Node.js is
     *   missing or does not start, the tool fails or its export cannot be read.
     */
    private void export(final List<String> names) {
        log.info("Loading the DL modules {}.", names);

        try(EvoalLang.Export export = startExport(names)) {
            ModuleLoaderBase.print(export);
            if(!export.isValid()) {
                log.error("An error was found in the DL modules {}. Please fix the shown errors and rerun EvoAl.",
                          names);
                throw new EvoAlShutDownException(ModuleLoaderBase.INVALID_CONFIGURATION);
            }

            final List<Resource> resources = readExport(names, export);
            final List<Resource> added = new ArrayList<>();
            for(final Resource resource : resources) {
                final URI source = resource.getURI();
                final Resource earlier = bySource.putIfAbsent(source, resource);
                if(earlier == null) {
                    added.add(resource);
                }
            }

            final RunRecord record = RunRecord.current();
            added.stream()
                 .map(Resource::getURI)
                 .forEach(record::configuration);
        }
    }

    /**
     * @return The loaded module of the file that the name stands for, or nothing if the file is not loaded.
     */
    private Optional<DefinitionModule> find(final String name) {
        final String path = name.replace('.', '/') + ".dl";
        final List<String> searchPath = searchPath();
        final Optional<Path> file = tool().findInFolders(path, searchPath);
        final Predicate<URI> isSourceOfName = file.isPresent() ? source -> isFile(source, file.get())
                                                               : source -> isJarEntry(source, path);

        return bySource.entrySet()
                       .stream()
                       .filter(entry -> isSourceOfName.test(entry.getKey()))
                       .map(Map.Entry::getValue)
                       .map(Resource::getContents)
                       .filter(contents -> !contents.isEmpty())
                       .map(contents -> contents.getFirst())
                       .filter(DefinitionModule.class::isInstance)
                       .map(DefinitionModule.class::cast)
                       .findFirst();
    }

    /**
     * @param source The URI of the file of a resource, whose special characters are encoded.
     * @param file An absolute file.
     * @return Whether the URI is the one of the file.
     */
    private static boolean isFile(final URI source, final Path file) {
        if(!source.isFile()) {
            return false;
        }

        final String sourceFile = source.toFileString();

        return file.equals(Path.of(sourceFile));
    }

    /**
     * @param source The URI of the file of a resource, whose special characters are encoded.
     * @param path The path of an entry of a jar, e.g. {@code de/evoal/core/math.dl}.
     * @return Whether the URI is the one of the entry ({@link ExportedModels#uriOf(String)}).
     */
    private static boolean isJarEntry(final URI source, final String path) {
        final String entry = "/" + path;

        return "classpath".equals(source.scheme()) && entry.equals(URI.decode(source.path()));
    }

    /**
     * @param name The qualified name of a DL module, e.g. {@code de.evoal.pipeline.base}.
     * @return The module.
     * @throws IllegalArgumentException Only if the module is not found: the tool does not find it, or its
     *   export lacks it.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#INVALID_CONFIGURATION} if the
     *   module or a file that it imports has errors, or {@value ModuleLoaderBase#TOOL_FAILURE} for every other
     *   failure: Node.js is missing or does not start, the tool fails or its export cannot be read.
     */
    public DefinitionModule module(final @NonNull String name) {
        return modules(List.of(name)).getFirst();
    }

    /**
     * Looks up several modules with at most one export, so that a module that they import exists once.
     *
     * @param names The qualified names of DL modules.
     * @return The modules, in the order of the names.
     * @throws IllegalArgumentException Only if a module is not found: the tool does not find it, and the
     *   message names the modules and has the message of the tool, or the export lacks it.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#INVALID_CONFIGURATION} if a
     *   module or a file that it imports has errors, or {@value ModuleLoaderBase#TOOL_FAILURE} for every other
     *   failure: Node.js is missing or does not start, the tool fails or its export cannot be read.
     */
    public synchronized List<DefinitionModule> modules(final @NonNull List<String> names) {
        final List<String> missing = names.stream()
                                          .filter(name -> find(name).isEmpty())
                                          .distinct()
                                          .toList();
        if(!missing.isEmpty()) {
            export(missing);
        }

        return names.stream()
                    .map(name -> find(name).orElseThrow(() -> notExported(name)))
                    .toList();
    }

    /**
     * @return The exception for a module that the export of the tool lacks.
     */
    private static IllegalArgumentException notExported(final String name) {
        final List<String> names = List.of(name);

        return notFound(names, "the export lacks it");
    }

    /**
     * @param names The names of the modules that were looked up.
     * @param reason Why they are not found, e.g. the message of the tool.
     * @return The exception for modules that are not found, which names them.
     */
    private static IllegalArgumentException notFound(final List<String> names, final String reason) {
        final String quoted = names.stream()
                                   .map(name -> "'" + name + "'")
                                   .collect(Collectors.joining(", "));
        final String subject = names.size() == 1 ? "The DL module " + quoted + " is"
                                                 : "The DL modules " + quoted + " are";

        return new IllegalArgumentException(subject + " not found: " + reason);
    }

    /**
     * @param failure A failure of the tool.
     * @return The modules that the tool does not find, as its standard error names them, empty if the failure
     *   has another cause.
     */
    private static List<String> notFoundModulesOf(final EvoalLangException failure) {
        final Optional<Integer> exitCode = failure.exitCode();
        final boolean isWrongCall = exitCode.isPresent() && exitCode.get() == EvoalLang.FAILURE;
        if(!isWrongCall) {
            return List.of();
        }

        final String errorOutput = failure.errorOutput();
        final Matcher matcher = NOT_FOUND.matcher(errorOutput);

        return matcher.results()
                      .map(result -> result.group(1))
                      .distinct()
                      .toList();
    }

    /**
     * Reads the models of an export, with the resources of the loaded configurations and of the earlier
     *   exports as known ones.
     *
     * @param names The names of the exported modules.
     * @return The resources of the export.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#TOOL_FAILURE} if the export
     *   cannot be read, e.g. since it has another version of the format, a model cannot be read or it refers to
     *   an object that is in no model. That is a failure of the tool, not a module that is not found.
     */
    private List<Resource> readExport(final List<String> names, final EvoalLang.Export export) {
        final Path folder = export.folder();
        final Map<URI, Resource> known = Map.copyOf(bySource);
        try {
            return ExportedModels.read(folder, exports, known);
        } catch(final IllegalArgumentException e) {
            final String exported = "the DL modules " + names;

            throw ModuleLoaderBase.unreadableExport(exported, e);
        }
    }

    /**
     * @return The folders of the search path of the run.
     */
    private List<String> searchPath() {
        final String searchPath = board == null ? null : board.getOrNull(CoreBlackboardEntries.SEARCH_PATH);

        return EvoalLang.entriesOf(searchPath);
    }

    /**
     * Starts the export of the modules, after the checks of Node.js.
     *
     * @return The export.
     * @throws IllegalArgumentException If the tool does not find a module (exit code {@value EvoalLang#FAILURE}
     *   with its message for {@code --module}). The message names the modules that the tool names.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#TOOL_FAILURE} for every other
     *   failure, e.g. a missing Node.js, a Node.js that does not start or a tool that fails or is killed, after
     *   the message of {@code evoal-lang.sh} or of the tool.
     */
    private EvoalLang.Export startExport(final List<String> names) {
        final EvoalLang evoalLang = tool();
        final List<String> searchPath = searchPath();
        try {
            final String nodeVersion = evoalLang.nodeVersion();
            RunRecord.current().setNodeVersion(nodeVersion);

            return evoalLang.export(Optional.empty(), names, searchPath);
        } catch(final EvoalLangException e) {
            final List<String> notFoundModules = notFoundModulesOf(e);
            if(notFoundModules.isEmpty()) {
                throw ModuleLoaderBase.toolFailure(e);
            }

            final String errorOutput = e.errorOutput();
            final IllegalArgumentException notFound = notFound(notFoundModules, errorOutput);
            notFound.initCause(e);

            throw notFound;
        }
    }

    /**
     * @return The tool of these modules.
     */
    private EvoalLang tool() {
        return tool == null ? EvoalLangOfRun.get() : tool;
    }
}
