package de.evoal.optimisation.main.constraints;

import java.util.List;

import org.eclipse.emf.common.util.EList;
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
 *   {@code import "data" from '…';}. The {@code constraints} sections of these modules belong to
 *   the problem, in addition to those of the modules that declare its features, e.g., a module
 *   that holds only correlations estimated by a pipeline.
 */
public final class ImportedDataModules {
    private ImportedDataModules() {
    }

    /**
     * @return The imported file, which is loaded if it is not loaded yet.
     */
    private static Resource load(final Resource importing, final Import imp) {
        final URI importedUri = ModuleLoaderBase.importedUri(importing, imp);
        final ResourceSet resources = importing.getResourceSet();
        try {
            return resources.getResource(importedUri, true);
        } catch(final RuntimeException e) {
            final String namespace = imp.getImportedNamespace();
            final URI importingUri = importing.getURI();

            throw new IllegalArgumentException("The module '" + namespace + "' imported by '" + importingUri
                                               + "' cannot be loaded.", e);
        }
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

        return module.getImports()
                     .stream()
                     .map(imp -> load(importing, imp))
                     .map(Resource::getContents)
                     .flatMap(EList::stream)
                     .filter(DataDescriptionModule.class::isInstance)
                     .map(DataDescriptionModule.class::cast)
                     .toList();
    }
}
