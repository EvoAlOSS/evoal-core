package de.evoal.optimisation.main.constraints;

import java.util.List;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.api.languages.ExportedSources;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ol.OptimisationModule;
import de.evoal.languages.v202704.ol.ProblemInstance;

/**
 * The DDL modules that the OL module specifying a problem imports with
 *   {@code import "data" from '…';}. The {@code constraints} sections of these modules belong to
 *   the problem, in addition to those of the modules that declare its features, e.g., a module
 *   that holds only correlations estimated by a pipeline. The export of the configuration names
 *   the files of the imports ({@link ExportedSources#importsOf}).
 */
public final class ImportedDataModules {
    private ImportedDataModules() {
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
     * @throws IllegalArgumentException if the module of the problem does not come from an export, which
     *   names the files of its imports.
     */
    public static List<DataDescriptionModule> of(final ProblemInstance problem) {
        final OptimisationModule module = moduleOf(problem);
        if(module == null || module.eResource() == null) {
            return List.of();
        }

        final Resource importing = module.eResource();
        final List<Resource> imported = ExportedSources.importsOf(importing)
                                                       .orElseThrow(() -> new IllegalArgumentException(
                                                               "The files of the imports of '" + importing.getURI()
                                                               + "' are unknown: it was not read through evoal-lang."));

        return imported.stream()
                       .map(Resource::getContents)
                       .flatMap(EList::stream)
                       .filter(DataDescriptionModule.class::isInstance)
                       .map(DataDescriptionModule.class::cast)
                       .toList();
    }
}
