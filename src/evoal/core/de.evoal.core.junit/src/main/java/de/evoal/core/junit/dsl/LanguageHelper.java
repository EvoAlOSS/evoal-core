package de.evoal.core.junit.dsl;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

import com.google.inject.Injector;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.resource.XtextResourceSet;

import de.evoal.languages.model.ddl.DdlPackage;
import de.evoal.languages.model.ddl.dsl.DataDescriptionLanguageStandaloneSetup;
import de.evoal.languages.model.dl.DlPackage;
import de.evoal.languages.model.dl.dsl.DefinitionLanguageStandaloneSetup;
import de.evoal.languages.model.generator.GeneratorPackage;
import de.evoal.languages.model.generator.dsl.GeneratorDSLStandaloneSetup;
import de.evoal.languages.model.mll.MllPackage;
import de.evoal.languages.model.mll.dsl.MachineLearningLanguageStandaloneSetup;
import de.evoal.languages.model.ol.OLPackage;
import de.evoal.languages.model.ol.dsl.OptimisationLanguageStandaloneSetup;

/**
 * Loads DSL files of EvoAl from the class path for tests. The extension of the file name selects
 *   the language: {@code ddl}, {@code dl}, {@code generator}, {@code mll} or {@code ol}, compared
 *   as written ({@code x.OL} is unknown).
 * <p>
 * The helper checks the syntax of every loaded file and resolves all references, also those of
 *   imported files. It does not validate the model: annotation checks, constraints and scale
 *   rules of a run are not applied. Tests that need them call the validators themselves.
 *   Warnings are logged and do not fail the load.
 * <p>
 * The languages are set up once per JVM, and each language keeps one Guice injector. Every
 *   load uses a new resource set, but the singletons of an injector (for example the scope
 *   providers) are shared by all tests of the JVM. A test that changes such a singleton, for
 *   example with {@code ClasspathGlobalScopeProvider.addSearchPath}, affects the tests after it.
 */
@Slf4j
public final class LanguageHelper {
    /**
     * The injector of each language, by the file extension.
     */
    private static final Map<String, Injector> INJECTORS;

    static {
        DdlPackage.eINSTANCE.eClass();
        DlPackage.eINSTANCE.eClass();
        GeneratorPackage.eINSTANCE.eClass();
        MllPackage.eINSTANCE.eClass();
        OLPackage.eINSTANCE.eClass();

        final Injector ddlInjector = new DataDescriptionLanguageStandaloneSetup().createInjectorAndDoEMFRegistration();
        final Injector dlInjector = new DefinitionLanguageStandaloneSetup().createInjectorAndDoEMFRegistration();
        final Injector generatorInjector = new GeneratorDSLStandaloneSetup().createInjectorAndDoEMFRegistration();
        final Injector mllInjector = new MachineLearningLanguageStandaloneSetup().createInjectorAndDoEMFRegistration();
        final Injector olInjector = new OptimisationLanguageStandaloneSetup().createInjectorAndDoEMFRegistration();

        INJECTORS = Map.of("ddl", ddlInjector,
                           "dl", dlInjector,
                           "generator", generatorInjector,
                           "mll", mllInjector,
                           "ol", olInjector);
    }

    private LanguageHelper() {}

    /**
     * @param resourceSet The resource set after loading.
     * @return One line per error of every resource in the set: the file, the line and the message.
     */
    private static List<String> errorsOf(final XtextResourceSet resourceSet) {
        return resourceSet.getResources()
                          .stream()
                          .flatMap(resource -> resource.getErrors()
                                                       .stream()
                                                       .map(error -> toText(resource, error)))
                          .toList();
    }

    /**
     * @param name The file name on the class path.
     * @return The extension of the file name, or an empty string if it has none.
     */
    private static String extensionOf(final String name) {
        final int fileNameStart = name.lastIndexOf('/') + 1;
        final String fileName = name.substring(fileNameStart);
        final int dot = fileName.lastIndexOf('.');

        if(dot < 0) {
            return "";
        }

        return fileName.substring(dot + 1);
    }

    /**
     * Loads a DSL file from the class path and fails if the file or one of the files it imports
     *   has a syntax or linking error.
     *
     * @param name The file name on the class path, for example {@code de/evoal/x/search.ol}.
     * @return The module of the file.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown or the file cannot be read.
     * @throws IllegalStateException if a loaded file has errors. The message names the file, the
     *   line and the text of each error.
     */
    public static <T extends EObject> T loadFromClasspath(final String name) {
        final XtextResourceSet resourceSet = newResourceSet(name);
        final Resource resource = loadResource(name, resourceSet);
        logWarnings(resourceSet);

        final List<String> errors = errorsOf(resourceSet);
        if(!errors.isEmpty()) {
            final String errorList = String.join("\n", errors);

            throw new IllegalStateException("The model file '" + name + "' or a file it imports has errors:\n"
                                            + errorList);
        }

        return moduleOf(name, resource);
    }

    /**
     * Loads a DSL file from the class path and returns its module even if a loaded file has
     *   syntax or linking errors. The errors are logged. Only for test fixtures that are broken
     *   on purpose, for example to test how a component reports an unresolved reference. Every
     *   other test uses {@link #loadFromClasspath(String)}.
     *
     * @param name The file name on the class path, for example {@code de/evoal/x/broken.ol}.
     * @return The module of the file as far as it could be parsed.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown or the file cannot be read.
     * @throws IllegalStateException if the file contains no module at all.
     */
    public static <T extends EObject> T loadFromClasspathAllowingErrors(final String name) {
        final XtextResourceSet resourceSet = newResourceSet(name);
        final Resource resource = loadResource(name, resourceSet);
        logWarnings(resourceSet);

        final List<String> errors = errorsOf(resourceSet);
        errors.forEach(error -> log.info("Expected error while loading '{}': {}", name, error));

        return moduleOf(name, resource);
    }

    /**
     * @param name The file name on the class path.
     * @param resourceSet The resource set to load the file into.
     * @return The resource of the file.
     */
    private static Resource loadResource(final String name, final XtextResourceSet resourceSet) {
        final URI modelURI = URI.createURI("classpath:/" + name);

        try {
            return resourceSet.getResource(modelURI, true);
        } catch(final RuntimeException e) {
            throw new IllegalArgumentException("Unable to read the model file '" + name + "' from the class path.", e);
        }
    }

    /**
     * Logs the warnings of every resource in the set.
     *
     * @param resourceSet The resource set after loading.
     */
    private static void logWarnings(final XtextResourceSet resourceSet) {
        for(final Resource resource : resourceSet.getResources()) {
            for(final Resource.Diagnostic warning : resource.getWarnings()) {
                final String text = toText(resource, warning);
                log.warn("Warning while loading: {}", text);
            }
        }
    }

    /**
     * @param name The file name on the class path.
     * @param resource The resource of the file.
     * @return The first root object of the resource, the module.
     * @param <T> The type of the module.
     */
    @SuppressWarnings("unchecked")
    private static <T extends EObject> T moduleOf(final String name, final Resource resource) {
        if(resource.getContents().isEmpty()) {
            throw new IllegalStateException("The model file '" + name + "' contains no module.");
        }

        return (T) resource.getContents().get(0);
    }

    /**
     * @param name The file name on the class path.
     * @return A new resource set of the file's language that resolves all references while loading.
     */
    private static XtextResourceSet newResourceSet(final String name) {
        final String extension = extensionOf(name);
        final Injector injector = INJECTORS.get(extension);

        if(injector == null) {
            final String knownExtensions = INJECTORS.keySet()
                                                    .stream()
                                                    .sorted()
                                                    .collect(Collectors.joining(", "));

            throw new IllegalArgumentException("The model file '" + name + "' has the unknown extension '"
                                               + extension + "'. Known extensions: " + knownExtensions + ".");
        }

        final XtextResourceSet resourceSet = injector.getInstance(XtextResourceSet.class);
        resourceSet.addLoadOption(XtextResource.OPTION_RESOLVE_ALL, Boolean.TRUE);
        resourceSet.addLoadOption(XtextResource.OPTION_ENCODING, "UTF-8");

        return resourceSet;
    }

    /**
     * @param resource The resource with the diagnostic.
     * @param diagnostic A syntax or linking error or a warning.
     * @return The file, the line and the message of the diagnostic.
     */
    private static String toText(final Resource resource, final Resource.Diagnostic diagnostic) {
        final URI uri = resource.getURI();

        return uri + ":" + diagnostic.getLine() + ": " + diagnostic.getMessage();
    }
}
