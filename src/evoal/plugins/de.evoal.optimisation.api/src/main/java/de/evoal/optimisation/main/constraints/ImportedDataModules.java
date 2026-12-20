package de.evoal.optimisation.main.constraints;

import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.language.api.ExportedSources;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * The DDL modules that a module imports with {@code import "data" from '…';}. The {@code constraints}
 *   sections of the modules that the OL module of a problem imports belong to the problem, in addition to
 *   those of the modules that declare its features, e.g., a module that holds only correlations
 *   estimated by a pipeline. The imports of a generator or an MLL module declare the data that the models
 *   of a memory model can refer to. The export of the configuration names the files of the imports
 *   ({@link ExportedSources#importsOf}).
 */
public final class ImportedDataModules {
    private ImportedDataModules() {
    }

    /**
     * @param element A module or an element of it, e.g. the problem of a run.
     * @return The imported DDL modules, in the order of the imports.
     * @throws IllegalArgumentException if the module does not come from an export, which
     *   names the files of its imports.
     */
    public static List<DataDescriptionModule> of(final @NonNull EObject element) {
        final Resource importing = element.eResource();
        if(importing == null) {
            return List.of();
        }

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
