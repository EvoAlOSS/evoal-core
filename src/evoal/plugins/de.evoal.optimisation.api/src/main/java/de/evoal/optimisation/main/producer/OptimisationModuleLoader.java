package de.evoal.optimisation.main.producer;

import jakarta.enterprise.context.ApplicationScoped;

import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.languages.v202704.ol.OptimisationModule;

/**
 * Loads OL modules, with the DL and DDL modules they import.
 */
@ApplicationScoped
public class OptimisationModuleLoader extends ModuleLoaderBase<OptimisationModule> {
    @Override
    protected OptimisationModule toModule(final Resource resource) {
        return (OptimisationModule) resource.getContents().get(0);
    }
}
