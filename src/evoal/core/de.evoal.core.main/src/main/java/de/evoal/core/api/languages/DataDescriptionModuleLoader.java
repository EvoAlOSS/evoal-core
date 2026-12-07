package de.evoal.core.api.languages;

import jakarta.enterprise.context.ApplicationScoped;

import com.google.inject.Injector;

import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.languages.model.base.dsl.BaseLanguageStandaloneSetup;
import de.evoal.languages.model.ddl.dsl.DataDescriptionLanguageStandaloneSetup;
import de.evoal.languages.model.dl.dsl.DefinitionLanguageStandaloneSetup;
import de.evoal.languages.v202704.base.impl.BasePackageImpl;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ddl.impl.DdlPackageImpl;
import de.evoal.languages.v202704.dl.impl.DlPackageImpl;

/**
 * Loads a DDL file with its imports, validates it and records it in the provenance of the run.
 *   A DDL file may import DL modules, e.g. {@code de.evoal.core.constraints}, so the DL is
 *   registered as well. An error of the validation ends EvoAl with exit code 3.
 */
@ApplicationScoped
public class DataDescriptionModuleLoader extends ModuleLoaderBase<DataDescriptionModule> {
    @Override
    protected void initializeEMF() {
        BasePackageImpl.init();
        DdlPackageImpl.init();
        DlPackageImpl.init();

        BaseLanguageStandaloneSetup.doSetup();
        DataDescriptionLanguageStandaloneSetup.doSetup();
        DefinitionLanguageStandaloneSetup.doSetup();
    }

    @Override
    protected Injector setupInjector() {
        final DataDescriptionLanguageStandaloneSetup setup = new DataDescriptionLanguageStandaloneSetup();

        return setup.createInjectorAndDoEMFRegistration();
    }

    @Override
    protected DataDescriptionModule toModule(final Resource resource) {
        return (DataDescriptionModule) resource.getContents().getFirst();
    }
}
