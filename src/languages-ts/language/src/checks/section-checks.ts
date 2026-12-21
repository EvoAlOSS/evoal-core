import type { AstNode, LangiumCoreServices, Reference, ValidationAcceptor } from 'langium';

import {
    isPipelineDefinition,
    isValueDefinitionReference,
    type ApplyStatement,
    type EvoalAstType,
    type PipelineStep,
    type ValueDefinitionReference
} from '../generated/ast.js';
import { isPipelineAsValue } from './pipeline-value-checks.js';

/**
 * Registers the checks of the names of pipelines with the language: a step, a value, e.g. `execute('validation')`,
 *   and a `write` can name the pipeline of a section that the MLL file does not contain.
 */
export function registerSectionChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        ApplyStatement: checkPipelines,
        PipelineStep: checkReference,
        ValueDefinitionReference: checkReference
    });
}

/**
 * Reports each pipeline of a `write` whose section is missing.
 */
function checkPipelines(statement: ApplyStatement, accept: ValidationAcceptor): void {
    for(const [index, reference] of statement.pipelines.entries()) {
        const name = missingSectionOf(reference);
        if(name !== undefined) {
            accept('warning', messageFor(name), { node: statement, property: 'pipelines', index });
        }
    }
}

/**
 * Reports a step or a value that is the pipeline of a section that is missing. A pipeline that is used as a value has
 *   an error already.
 */
function checkReference(node: PipelineStep | ValueDefinitionReference, accept: ValidationAcceptor): void {
    const hasError = isValueDefinitionReference(node) && isPipelineAsValue(node);
    const name = missingSectionOf(node.definition);
    if(name !== undefined && !hasError) {
        accept('warning', messageFor(name), { node, property: 'definition' });
    }
}

/**
 * @param name The name of the section, `validation` or `preparation`.
 */
function messageFor(name: string): string {
    return `The module does not specify ${name} steps, so the pipeline '${name}' is empty.`;
}

/**
 * @returns The name of the pipeline if its section is missing in the file. The document factory adds an empty one,
 *   which has no text.
 */
function missingSectionOf(reference: Reference<AstNode> | undefined): string | undefined {
    const definition = reference?.ref;
    const isAdded = isPipelineDefinition(definition) && definition.$cstNode === undefined;

    return isAdded ? definition.name : undefined;
}
