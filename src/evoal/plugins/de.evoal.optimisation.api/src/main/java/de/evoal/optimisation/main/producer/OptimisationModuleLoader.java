package de.evoal.optimisation.main.producer;

import jakarta.enterprise.context.ApplicationScoped;

import com.google.inject.Injector;

import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.languages.model.ddl.dsl.DataDescriptionLanguageStandaloneSetup;
import de.evoal.languages.model.dl.dsl.DefinitionLanguageStandaloneSetup;
import de.evoal.languages.model.ol.dsl.OptimisationLanguageStandaloneSetup;
import de.evoal.languages.v202704.ddl.impl.DdlPackageImpl;
import de.evoal.languages.v202704.dl.impl.DlPackageImpl;
import de.evoal.languages.v202704.ol.OptimisationModule;
import de.evoal.languages.v202704.ol.impl.OLPackageImpl;

/**
 * Loads OL modules, with the DL and DDL modules they import.
 */
@ApplicationScoped
public class OptimisationModuleLoader extends ModuleLoaderBase<OptimisationModule> {
    @Override
    protected void initializeEMF() {
        OLPackageImpl.init();
        DlPackageImpl.init();
        DdlPackageImpl.init();

        OptimisationLanguageStandaloneSetup.doSetup();
        DefinitionLanguageStandaloneSetup.doSetup();
        DataDescriptionLanguageStandaloneSetup.doSetup();
    }

    @Override
    protected Injector setupInjector() {
        final Injector injector = new OptimisationLanguageStandaloneSetup().createInjectorAndDoEMFRegistration();

        // do not remove the following line even if the injector is not used. Otherwise, parsing ol files breaks.
        new DefinitionLanguageStandaloneSetup().createInjectorAndDoEMFRegistration();

        return injector;
    }

    protected OptimisationModule toModule(final Resource resource) {
        return (OptimisationModule) resource.getContents().get(0);
    }
}
