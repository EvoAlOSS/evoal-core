package de.evoal.optimisation.main.constraints;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.languages.v202704.base.Import;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ol.OptimisationModule;
import de.evoal.languages.v202704.ol.ProblemInstance;

/**
 * The DDL modules that the OL module specifying a problem imports with
 *   {@code import "data" from …;}. The {@code constraints} sections of these modules belong to
 *   the problem, in addition to those of the modules that declare its features, e.g., a module
 *   that holds only correlations estimated by a pipeline.
 */
public final class ImportedDataModules {
    /**
     * The language of a DDL import.
     */
    private static final String DATA = "data";

    private ImportedDataModules() {
    }

    /**
     * @return Whether the URI of the resource ends with the file name.
     */
    private static boolean hasFilename(final Resource resource, final String filename) {
        final String uri = resource.getURI()
                                   .toString();

        return uri.endsWith(filename);
    }

    private static DataDescriptionModule load(final Resource importing, final Import imp) {
        final ResourceSet resources = importing.getResourceSet();
        final String filename = "/" + imp.getFilename();

        Resource resource = resources.getResources()
                                     .stream()
                                     .filter(loaded -> hasFilename(loaded, filename))
                                     .findFirst()
                                     .orElse(null);
        if(resource == null) {
            final URI importedUri = ModuleLoaderBase.importedUri(importing, imp);
            try {
                resource = resources.getResource(importedUri, true);
            } catch(final RuntimeException e) {
                final String namespace = imp.getImportedNamespace();
                final URI importingUri = importing.getURI();

                throw new IllegalArgumentException("The DDL module '" + namespace + "' imported by '" + importingUri
                                                   + "' cannot be loaded.", e);
            }
        }

        final boolean isEmpty = resource == null || resource.getContents().isEmpty();
        if(isEmpty || !(resource.getContents().getFirst() instanceof DataDescriptionModule ddl)) {
            final String namespace = imp.getImportedNamespace();
            final URI importingUri = importing.getURI();

            throw new IllegalArgumentException("The DDL module '" + namespace + "' imported by '" + importingUri
                                               + "' cannot be found.");
        }

        return ddl;
    }

    private static OptimisationModule moduleOf(final ProblemInstance problem) {
        EObject current = problem;
        while(current != null && !(current instanceof OptimisationModule)) {
            current = current.eContainer();
        }

        return (OptimisationModule) current;
    }

    /**
     * @param problem The problem of a run.
     * @return The imported DDL modules, in the order of the imports.
     * @throws IllegalArgumentException if an imported module cannot be loaded.
     */
    public static List<DataDescriptionModule> of(final ProblemInstance problem) {
        final OptimisationModule module = moduleOf(problem);
        if(module == null || module.eResource() == null) {
            return List.of();
        }

        final Resource importing = module.eResource();
        final List<DataDescriptionModule> result = new ArrayList<>();
        for(final Import imp : module.getImports()) {
            final String language = imp.getLanguage();
            if(DATA.equals(language)) {
                final DataDescriptionModule loaded = load(importing, imp);
                result.add(loaded);
            }
        }

        return result;
    }
}
