package de.evoal.surrogate.main.cdi;

import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.surrogate.api.SurrogateBlackboardEntries;
import org.eclipse.emf.ecore.resource.Resource;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Loads MLL modules, with the files they import.
 */
@ApplicationScoped
public class MachineLearningModuleLoader extends ModuleLoaderBase<MachineLearningModule> {
    public MachineLearningModule load() {
        final String configurationFileName = board.get(SurrogateBlackboardEntries.SURROGATE_CONFIGURATION_FILE);

        return load(configurationFileName);
    }

    @Override
    protected MachineLearningModule toModule(final Resource resource) {
        return (MachineLearningModule) resource.getContents().get(0);
    }
}
