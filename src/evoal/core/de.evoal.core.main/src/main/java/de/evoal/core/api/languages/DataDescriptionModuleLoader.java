package de.evoal.core.api.languages;

import jakarta.enterprise.context.ApplicationScoped;

import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * Loads a DDL file with its imports, validates it and records it in the provenance of the run.
 *   An error of the configuration ends EvoAl with exit code 3.
 */
@ApplicationScoped
public class DataDescriptionModuleLoader extends ModuleLoaderBase<DataDescriptionModule> {
    @Override
    protected DataDescriptionModule toModule(final Resource resource) {
        return (DataDescriptionModule) resource.getContents().getFirst();
    }
}
