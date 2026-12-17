package de.evoal.pipeline.api.cdi;

import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.languages.v202704.generator.GeneratorModule;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.emf.ecore.resource.Resource;

/**
 * Loads a pipeline configuration (a {@code .generator} file) and the files it imports, and
 *   validates them like every other configuration before the pipeline runs.
 */
@ApplicationScoped
public class GeneratorModuleLoader extends ModuleLoaderBase<GeneratorModule> {
    @Override
    protected GeneratorModule toModule(final Resource resource) {
        return (GeneratorModule) resource.getContents().get(0);
    }
}
