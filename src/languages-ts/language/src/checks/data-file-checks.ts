import { AstUtils, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isApplyStatement,
    isConcreteStep,
    isTaskDescription,
    type EvoalAstType,
    type MachineLearningModule,
    type WriteStatement
} from '../generated/ast.js';
import { loaderMessage, noModelsMessage, structuredNamesOf } from './structured-data.js';
import { useCasesOf } from './use-cases.js';
import { statementText } from './write-checks.js';

/**
 * Registers the checks that the data files of `write` (of both forms) and of a derived use case hold no models with
 *   the language.
 */
export function registerDataFileChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        MachineLearningModule: checkDerivedUseCase,
        WriteStatement: checkStatement
    });
}

/**
 * Reports the structured features of the learning task if a use case that the module lacks reads them from the data
 *   files. The derived use case of learning or testing starts with a loader (`useCasesOf`).
 */
function checkDerivedUseCase(module: MachineLearningModule, accept: ValidationAcceptor): void {
    const { task } = module;
    const loader = derivedLoaderOf(module);
    // the task is missing while the file is written
    if(task === undefined || loader === undefined) {
        return;
    }

    const inputs = structuredNamesOf(task.inputs.map(({ ref }) => ref));
    const outputs = structuredNamesOf(task.outputs.map(({ ref }) => ref));
    const names = [...new Set([...inputs, ...outputs])];
    if(names.length > 0) {
        const property = inputs.length > 0 ? 'inputs' : 'outputs';
        accept('error', loaderMessage(loader, names), { node: task, property });
    }
}

/**
 * Reports a `write` in a module with structured data, with the message of Java: it writes all data of the module,
 *   also of the pipelines that it does not name.
 */
function checkStatement(statement: WriteStatement, accept: ValidationAcceptor): void {
    const names = structuredNamesOf(dataAround(statement));
    if(names.length > 0) {
        const action = `${statementText(statement)} writes all data of the module, but cannot write`;
        const solution = "Use 'execute' with a step 'writer' that reads only the other data.";
        const message = noModelsMessage(action, names, solution);
        if(isApplyStatement(statement)) {
            accept('error', message, { node: statement, property: 'file' });
        } else {
            accept('error', message, { node: statement, keyword: 'write' });
        }
    }
}

/**
 * @returns The data of the steps of the module, and of the learning task of an MLL module.
 */
function dataAround(statement: WriteStatement): unknown[] {
    const root = AstUtils.findRootNode(statement);
    const data: unknown[] = [];
    for(const node of AstUtils.streamAst(root)) {
        if(isConcreteStep(node)) {
            data.push(...node.reads.map(({ definition }) => definition?.ref),
                      ...node.writes.map(({ definition }) => definition?.ref));
        } else if(isTaskDescription(node)) {
            data.push(...node.inputs.map(({ ref }) => ref), ...node.outputs.map(({ ref }) => ref));
        }
    }

    return data;
}

/**
 * @returns The loader of the first use case that EvoAl derives for the module, `undefined` if none reads a file.
 */
function derivedLoaderOf(module: MachineLearningModule): string | undefined {
    return useCasesOf(module).withStatements
                             .filter(({ block }) => block === undefined)
                             .flatMap(({ executions }) => executions.flat())
                             .map(({ kind, step }) => step === undefined ? kind : undefined)
                             .find(kind => kind === 'training-data-loader' || kind === 'test-data-loader');
}
