package de.evoal.core.api.languages;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.Reception;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import com.google.inject.Injector;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.resource.XtextResourceSet;

import de.evoal.languages.utils.scoping.ClasspathGlobalScopeProvider;
import de.evoal.languages.utils.scoping.ImportLanguage;
import de.evoal.languages.v202704.base.Import;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.api.validation.components.MetaValidationComponent;
import de.evoal.core.api.validation.model.Diagnostics;

@Slf4j
public abstract class ModuleLoaderBase<T extends EObject> {
    @Inject
    protected Blackboard board;

    @Inject
    protected MetaValidationComponent validator;

    protected boolean observedErrors = false;

    public T load(final String filename) {
        log.info("Loading DSL configuration from file '{}' in '{}'.", filename, new File(".").getAbsolutePath());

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

        initializeEMF();

        final URI modelURI = URI.createFileURI(configurationFile.getAbsolutePath());

        return read(modelURI);
    }

    public T load(final URI modelURI) {
        log.info("Loading DSL configuration from URI '{}'.", modelURI);

        initializeEMF();

        return read(modelURI);
    }


    /**
     * Initialize the model packages and perform the parser setup.
     */
    protected abstract void initializeEMF();

    /**
     * Parses the configuration file with its imports, validates them and returns the module.
     *   The file and every file it imports, directly or indirectly, are parsed once: the
     *   imports are followed with a work list, so imports that no reference points into are
     *   loaded and validated as well, and cycles of imports need no special treatment. The imports
     *   of a file with syntax errors are not followed: they may be incomplete, and the validation
     *   reports the errors.
     *
     * @param modelURI The configuration file to read.
     * @return The module of the configuration file.
     * @throws IllegalArgumentException if a file cannot be read, with an {@link EvoalIOException}
     *   that names the file as cause, or if the language of an import is unknown.
     */
    private T read(final URI modelURI) {
        log.debug("Reading model file {}.", modelURI);

        final Injector injector = setupInjector();

        final XtextResourceSet resourceSet = injector.getInstance(XtextResourceSet.class);
        resourceSet.addLoadOption(XtextResource.OPTION_RESOLVE_ALL, Boolean.TRUE);
        resourceSet.addLoadOption(XtextResource.OPTION_ENCODING, "UTF-8");

        final Resource root = loadWithImports(resourceSet, modelURI);
        EcoreUtil.resolveAll(resourceSet);
        importsFirst(resourceSet, root);

        observedErrors = false;
        validate(resourceSet);

        // the files of the configuration (with their imports) belong to the provenance of the run
        resourceSet.getResources()
                   .forEach(loaded -> RunRecord.current().configuration(loaded.getURI()));

        if(observedErrors) {
            log.error("An error was found while validating '{}'. Please fix the shown errors and rerun EvoAl.",
                      modelURI);
            throw new EvoAlShutDownException(3);
        }

        return toModule(root);
    }

    /**
     * Loads the file and every file it imports, directly or indirectly, each once. The imports of
     *   a file with syntax errors are not followed.
     *
     * @param resourceSet The resource set to load into.
     * @param modelURI The configuration file.
     * @return The resource of the configuration file.
     */
    private static Resource loadWithImports(final ResourceSet resourceSet, final URI modelURI) {
        final Resource root = load(resourceSet, modelURI, modelURI);
        final Set<URI> visited = new HashSet<>();
        final Deque<Resource> pending = new ArrayDeque<>();
        visited.add(modelURI);
        pending.add(root);

        while(!pending.isEmpty()) {
            final Resource resource = pending.poll();
            if(hasSyntaxErrors(resource)) {
                continue;
            }

            final List<URI> imported = importsOf(resource).map(imp -> importedUri(resource, imp))
                                                          .toList();
            for(final URI uri : imported) {
                if(visited.add(uri)) {
                    final Resource importedResource = load(resourceSet, uri, resource.getURI());
                    pending.add(importedResource);
                }
            }
        }

        return root;
    }

    /**
     * Orders the resources as the validation needs them: every file after the files it imports,
     *   as far as cycles allow, and the configuration file last, also behind files that no
     *   import names. The validation of the configuration creates the dynamic classes of the DL
     *   types it uses and attaches their mapping to the parsed definitions, so the files of the
     *   definitions must be validated before.
     *
     * @param resourceSet The loaded resources.
     * @param root The resource of the configuration file.
     */
    static void importsFirst(final ResourceSet resourceSet, final Resource root) {
        final List<Resource> order = new ArrayList<>();
        final Set<Resource> visited = new HashSet<>();
        addAfterImports(resourceSet, root, visited, order);

        final EList<Resource> resources = resourceSet.getResources();
        for(int index = 0; index < order.size(); ++index) {
            final Resource resource = order.get(index);
            resources.move(index, resource);
        }

        // a resource that no import names, e.g. one loaded through a reference, stays behind the
        // ordered ones, so the configuration file is moved to the end
        final int last = resources.size() - 1;
        resources.move(last, root);
    }

    /**
     * Adds the loaded files the resource imports, depth first, and then the resource. An import
     *   without a loaded file, e.g. an incomplete one in a file with syntax errors, is left out.
     */
    private static void addAfterImports(final ResourceSet resourceSet, final Resource resource,
                                        final Set<Resource> visited,
                                        final List<Resource> order) {
        if(!visited.add(resource)) {
            return;
        }

        // asking the resource set for a file that is missing on the class path would throw
        importsOf(resource).map(imp -> resolve(resource, imp))
                           .filter(uri -> EcoreUtil2.isValidUri(resource, uri))
                           .map(uri -> resourceSet.getResource(uri, false))
                           .filter(Objects::nonNull)
                           .forEach(imported -> addAfterImports(resourceSet, imported, visited, order));

        order.add(resource);
    }

    /**
     * @return Whether the resource has syntax errors.
     */
    private static boolean hasSyntaxErrors(final Resource resource) {
        return resource instanceof final XtextResource xtextResource
               && xtextResource.getParseResult().hasSyntaxErrors();
    }

    /**
     * @return The imports of the resource.
     */
    private static Stream<Import> importsOf(final Resource resource) {
        final Spliterator<EObject> contents = Spliterators.spliteratorUnknownSize(resource.getAllContents(),
                                                                                  Spliterator.ORDERED);

        return StreamSupport.stream(contents, false)
                            .filter(Import.class::isInstance)
                            .map(Import.class::cast);
    }

    /**
     * Loads one file of the configuration.
     *
     * @param resourceSet The resource set to load into.
     * @param uri The file.
     * @param importer The file that imports it, the file itself for the configuration file.
     * @return The resource.
     * @throws IllegalArgumentException if the file cannot be read.
     */
    private static Resource load(final ResourceSet resourceSet, final URI uri, final URI importer) {
        log.debug("Loading {}.", uri);

        try {
            return resourceSet.getResource(uri, true);
        } catch(final RuntimeException e) {
            final String message = uri.equals(importer)
                                   ? "Cannot read the configuration file '" + uri + "'."
                                   : "Cannot read the file '" + uri + "' that '" + importer + "' imports.";
            final Throwable cause = e.getCause() == null ? e : e.getCause();
            final EvoalIOException failure = new EvoalIOException(message, cause);

            throw new IllegalArgumentException(message + " " + cause.getMessage(), failure);
        }
    }

    /**
     * Runs the validators on all loaded resources. A validator may end the validation with an
     *   exception after it reported an error, e.g. the {@code XtextResourceValidator} for a file
     *   that cannot be parsed, so that no other validator sees the broken model. Such an
     *   exception is not an error of its own: the reported errors stop EvoAl like every other
     *   validation error.
     *
     * @param resourceSet The loaded resources.
     */
    private void validate(final XtextResourceSet resourceSet) {
        try {
            validator.validate(resourceSet);
        } catch (final Exception e) {
            if (!observedErrors) {
                throw e;
            }

            log.debug("The validation ended after an error.", e);
        }
    }

    public void receive(@Observes(notifyObserver = Reception.IF_EXISTS) final Diagnostics diag) {
        if(Diagnostics.Level.Error.equals(diag.level())) {
            log.error("Observed {} error.", diag);
            observedErrors = true;
        }
    }

    /**
     * Creates and setups the injector for creating the parser.
     *
     * @return A valid injector.
     */
    protected abstract Injector setupInjector();

    /**
     * Extracts the module from the resource.
     *
     * @param resource The loaded resource.
     * @return The root module.
     */
    protected abstract T toModule(final Resource resource);

    /**
     * Resolves an import the same way as the scoping of the languages
     *   ({@link ClasspathGlobalScopeProvider.CustomUriResolver}): a file on the search path,
     *   relative to the importing resource, otherwise a resource on the classpath.
     *
     * @param resource The importing resource.
     * @param imp The import.
     * @return The URI of the imported file.
     * @throws IllegalArgumentException if the import has no target or its language is unknown.
     */
    public static URI importedUri(final Resource resource, final Import imp) {
        if(imp.getImportedNamespace() == null) {
            throw new IllegalArgumentException("An import in '" + resource.getURI() + "' has no target.");
        }

        final URI uri = resolve(resource, imp);
        if(uri == null) {
            final String knownLanguages = ImportLanguage.extensions()
                                                        .keySet()
                                                        .stream()
                                                        .sorted()
                                                        .collect(Collectors.joining("', '", "'", "'"));

            throw new IllegalArgumentException("Unknown language '" + imp.getLanguage() + "' in the import of '"
                                               + imp.getImportedNamespace() + "' in '" + resource.getURI()
                                               + "'. Known languages: " + knownLanguages + ".");
        }

        return uri;
    }

    /**
     * @return The URI of the imported file, or {@code null} if the import has no target or its
     *   language is unknown.
     */
    private static URI resolve(final Resource resource, final Import imp) {
        final String resolved = new ClasspathGlobalScopeProvider.CustomUriResolver().apply(imp);
        if(resolved == null) {
            return null;
        }

        final URI uri = URI.createURI(resolved);

        return uri.isRelative() ? uri.resolve(resource.getURI()) : uri;
    }
}
