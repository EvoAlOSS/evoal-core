package de.evoal.languages.mll.dsl.linking;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.diagnostics.IDiagnosticConsumer;
import org.eclipse.xtext.linking.lazy.LazyLinker;

import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.generator.GeneratorFactory;
import de.evoal.languages.v202704.generator.PipelineDefinition;
import de.evoal.languages.v202704.mll.MachineLearningModule;

/**
 * Adds the optional sections that a machine-learning module leaves out, before its references are
 *   linked: missing validation or preparation steps are an empty pipeline of that name, so that the
 *   use cases can refer to it, and a missing goodness of fit is an empty block.
 */
public class MachineLearningLanguageLinker extends LazyLinker {
    private static void addMissingSections(final MachineLearningModule module) {
        if(module.getValidation() == null) {
            final PipelineDefinition validation = emptyPipeline("validation");
            module.setValidation(validation);
        }

        if(module.getPreparation() == null) {
            final PipelineDefinition preparation = emptyPipeline("preparation");
            module.setPreparation(preparation);
        }

        if(module.getGof() == null) {
            final Block gof = ExecutionFactory.eINSTANCE.createBlock();
            module.setGof(gof);
        }
    }

    @Override
    protected void beforeModelLinked(final EObject model, final IDiagnosticConsumer diagnosticsConsumer) {
        super.beforeModelLinked(model, diagnosticsConsumer);

        if(model instanceof MachineLearningModule module) {
            addMissingSections(module);
        }
    }

    private static PipelineDefinition emptyPipeline(final String name) {
        final PipelineDefinition pipeline = GeneratorFactory.eINSTANCE.createPipelineDefinition();
        pipeline.setName(name);

        return pipeline;
    }
}
