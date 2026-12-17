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

@ApplicationScoped
public class GeneratorModelTransformer extends ModelTransformer {
    @Inject
    private DefinitionModules definitions;

    @Override
    protected Collection<EPackage> mappedPackages() {
        return List.of(CorePackage.eINSTANCE);
    }

    public PipelineModule transform(final GeneratorModule module, final Space space) {
        this.space = space;
        final GeneratorDSLConverter converter = new GeneratorDSLConverter(space, this, definitions::modules);
        final PipelineModule pipelineModule = converter.convert(module);

        return checkConfiguredBy(pipelineModule);
    }
}
