package de.evoal.surrogate.main.cdi;

import java.util.List;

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
    /**
     * @return The module of the MLL file of {@value SurrogateBlackboardEntries#SURROGATE_CONFIGURATION_FILE}.
     */
    public MachineLearningModule load() {
        return load(List.of());
    }

    /**
     * @param overrides The overrides of values of the file in their order, see {@link #load(String, List)}.
     * @return The module of the MLL file of {@value SurrogateBlackboardEntries#SURROGATE_CONFIGURATION_FILE}, with
     *   the overridden values.
     */
    public MachineLearningModule load(final List<String> overrides) {
        final String configurationFileName = board.get(SurrogateBlackboardEntries.SURROGATE_CONFIGURATION_FILE);

        return load(configurationFileName, overrides);
    }

    @Override
    protected MachineLearningModule toModule(final Resource resource) {
        return (MachineLearningModule) resource.getContents().get(0);
    }
}
