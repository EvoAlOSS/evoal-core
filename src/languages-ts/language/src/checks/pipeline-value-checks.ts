import type { AstNode, LangiumCoreServices, ValidationAcceptor } from 'langium';

import {
    isArrayExpression,
    isCall,
    isCallStatement,
    isPipelineDefinition,
    isValueRange,
    type EvoalAstType,
    type ValueDefinitionReference
} from '../generated/ast.js';
import { expectationOf } from '../types/expected-type.js';

/** The kinds of the types of the parameters that take a pipeline, e.g. the one of `execute`. */
const PIPELINE_PARAMETERS: ReadonlySet<string | undefined> = new Set(['expression', 'literal', undefined]);

/**
 * Registers the check of the references to pipelines with the language. A pipeline and a constant are both found by
 *   their names alone, but a pipeline has no value, so a run stops where it needs one.
 */
export function registerPipelineValueChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ ValueDefinitionReference: checkPipelineValue });
}

/**
 * Reports a pipeline that is used as a value, e.g. as the value of a constant or an attribute or as an operand.
 */
function checkPipelineValue(reference: ValueDefinitionReference, accept: ValidationAcceptor): void {
    if(isPipelineAsValue(reference)) {
        const name = reference.definition?.ref?.name;
        accept('error',
               `'${name}' is a pipeline and has no value. Name a constant or write a value here.`,
               { node: reference });
    }
}

/**
 * @returns Whether the reference names a pipeline in a place that needs a value. A statement can name pipelines: in the
 *   arguments of its call, if the parameter takes them, e.g. `execute('main')`, and in the elements of its loop.
 */
export function isPipelineAsValue(reference: ValueDefinitionReference): boolean {
    if(!isPipelineDefinition(reference.definition?.ref)) {
        return false;
    }

    let part: AstNode = reference;
    while(isArrayExpression(part.$container)) {
        part = part.$container;
    }

    const container = part.$container;
    const isArgument = isCall(container) && isCallStatement(container.$container);
    if(isArgument) {
        const expectation = expectationOf(reference);

        return !PIPELINE_PARAMETERS.has(expectation?.type.kind);
    }

    return !isValueRange(container);
}
