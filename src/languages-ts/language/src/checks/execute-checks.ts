import { AstUtils, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isArrayExpression,
    isMachineLearningModule,
    isPipelineDefinition,
    isStep,
    isValueDefinitionReference,
    type Call,
    type EvoalAstType
} from '../generated/ast.js';
import { textOfExpression } from '../interpreter/expression-text.js';
import { qualifiedNameOf } from '../names.js';

/** The function that runs a pipeline or an array of steps. */
export const EXECUTE = 'de.evoal.pipeline.base.execute';

/**
 * Registers the check of the argument of `'execute'` in an MLL file with the language. Java checks the same when it
 *   converts the use cases at the start of a run (`ExecutionModelConverter`). A generator file can also name a
 *   pipeline by a string, which can depend on a loop variable, so a run checks it there.
 */
export function registerExecuteChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ Call: checkExecutable });
}

/**
 * Reports an argument of `'execute'` in an MLL file that is neither a pipeline nor an array of steps, with the message
 *   of Java. The check of the types reports another number of arguments.
 */
function checkExecutable(call: Call, accept: ValidationAcceptor): void {
    const definition = call.function?.ref;
    const isExecute = definition !== undefined && qualifiedNameOf(definition) === EXECUTE;
    if(!isExecute || call.parameters.length !== 1 || !isMachineLearningModule(AstUtils.findRootNode(call))) {
        return;
    }

    const [argument] = call.parameters;
    const isReference = isValueDefinitionReference(argument);
    const target = isReference ? argument.definition?.ref : undefined;
    const isPipeline = isPipelineDefinition(target);
    // the grammar does not mix steps with other elements
    const isArrayOfSteps = isArrayExpression(argument) && argument.values.some(isStep);
    // a name that links to nothing has an error already
    const isUnlinked = isReference && target === undefined;
    if(isPipeline || isArrayOfSteps || isUnlinked) {
        return;
    }

    accept('error',
           `${textOfExpression(argument)} is no pipeline or array of steps, e.g. 'validation' or `
           + "[pipeline 'validation'].",
           { node: argument });
}
