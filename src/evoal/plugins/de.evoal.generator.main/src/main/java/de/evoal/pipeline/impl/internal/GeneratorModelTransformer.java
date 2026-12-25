package de.evoal.pipeline.impl.internal;

import java.util.Collection;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EPackage;

import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.languages.DefinitionModules;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * Transforms a generator module into the pipeline module that a run executes, with the configurations of its
 *   steps as objects of the runtime model.
 */
@ApplicationScoped
public class GeneratorModelTransformer extends ModelTransformer {
    @Inject
    private DefinitionModules definitions;

    @Override
    protected Collection<EPackage> mappedPackages() {
        return List.of(CorePackage.eINSTANCE);
    }

    /**
     * @param module The generator module.
     * @param space The space of the data of the module.
     * @return The pipeline module. Every configuration that a reference holds has the DL type of the reference.
     * @throws IllegalArgumentException if a reference holds a configuration of the wrong DL type.
     */
    public PipelineModule transform(final GeneratorModule module, final Space space) {
        this.space = space;
        final GeneratorDSLConverter converter = new GeneratorDSLConverter(space, this, definitions::modules);
        final PipelineModule pipelineModule = converter.convert(module);

        return checkConfiguredBy(pipelineModule);
    }
}
