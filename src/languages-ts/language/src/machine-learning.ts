import type { AstNode } from 'langium';

import { isMachineLearningModule, type MachineLearningModule, type PipelineDefinition } from './generated/ast.js';

/**
 * Adds the sections that an MLL module leaves out, as Xtext's `MachineLearningLanguageLinker` does
 *   before linking: missing validation or preparation steps are an empty pipeline of that name, so
 *   that `pipeline 'validation'` links, and a missing goodness of fit is an empty block. The
 *   document factory calls it right after parsing, so that the syntax tree is complete in every
 *   later phase.
 *
 * @param root The root of a parsed document. Only an MLL module is changed.
 */
export function addMissingSections(root: AstNode): void {
    if(!isMachineLearningModule(root)) {
        return;
    }

    root.validation ??= emptyPipeline(root, 'validation');
    root.preparation ??= emptyPipeline(root, 'preparation');
    root.gof ??= { $type: 'Block', $container: root, $containerProperty: 'gof', statements: [] };
}

/**
 * @returns An empty pipeline of the name in the module, with the name as its property in the module.
 */
function emptyPipeline(module: MachineLearningModule, name: 'validation' | 'preparation'): PipelineDefinition {
    return {
        $type: 'PipelineDefinition',
        $container: module,
        $containerProperty: name,
        name,
        steps: [],
        constraints: []
    };
}
