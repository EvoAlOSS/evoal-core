import type { ValidationAcceptor } from 'langium';

import type { Instance } from '../../generated/ast.js';
import { noModelsMessage, structuredNamesOf } from '../structured-data.js';
import type { TypeChecker } from '../type-checker.js';
import { stepOf, type StepDataKeyword } from './step-data.js';

/** The lists with the data of a step. */
const KEYWORDS: readonly StepDataKeyword[] = ['reads', 'writes'];

/**
 * The step `'csv-writer'` writes a value of the pipeline and no data, as `CsvValueWriter` of Java says at its start.
 */
export const CSV_WRITER: TypeChecker = {
    type: 'de.evoal.pipeline.io.csv-writer',
    check: (instance, accept) => checkNoData(instance, 'csv-writer', accept)
};

/**
 * The step `reader` reads no structured data, as `Reader` of Java requires before it opens the file.
 */
export const READER: TypeChecker = {
    type: 'de.evoal.pipeline.io.reader',
    check: (instance, accept) => {
        const solution = "Remove it from the 'writes' of the step. The step 'memory-model-reader' reads the models of "
                         + 'a finished run.';
        checkNoModels(instance, 'writes', names => noModelsMessage("'reader' cannot read", names, solution), accept);
    }
};

/**
 * The step `'split-writer'` writes no structured data, as `SplitWriter` of Java requires before it creates the files.
 */
export const SPLIT_WRITER_DATA: TypeChecker = {
    type: 'de.evoal.pipeline.io.split-writer',
    check: (instance, accept) => {
        const solution = "Remove it from the 'reads' of the step.";
        checkNoModels(instance, 'reads', names => noModelsMessage("'split-writer' cannot write", names, solution),
                      accept);
    }
};

/**
 * The step `template` uses values of the pipeline and no data, as `TemplateSink` of Java says at its start.
 */
export const TEMPLATE: TypeChecker = {
    type: 'de.evoal.pipeline.io.template',
    check: (instance, accept) => checkNoData(instance, 'template', accept)
};

/**
 * The step `writer` writes the data of its `reads`, at least one and no structured data, as `Writer` of Java requires
 *   before it creates the file.
 */
export const WRITER: TypeChecker = {
    type: 'de.evoal.pipeline.io.writer',
    check: (instance, accept) => {
        const step = stepOf(instance);
        if(step !== undefined && step.reads.length === 0) {
            accept('error', "'writer' writes the features of its 'reads'. Add reads [...] to the step.",
                   { node: instance, property: 'definition' });
        }

        const solution = "Remove it from the 'reads' of the step.";
        checkNoModels(instance, 'reads', names => noModelsMessage("'writer' cannot write", names, solution), accept);
    }
};

/**
 * Reports a step that reads or writes data although its component uses none, once for both lists.
 */
function checkNoData(instance: Instance, component: string, accept: ValidationAcceptor): void {
    const step = stepOf(instance);
    const property = KEYWORDS.find(keyword => step !== undefined && step[keyword].length > 0);
    if(step !== undefined && property !== undefined) {
        accept('error',
               `'${component}' reads and writes no data. Remove its 'reads' and 'writes'.`,
               { node: step, property });
    }
}

/**
 * Reports the structured data of the list of the step, once and at the list.
 *
 * @param messageFor Creates the message from the names of the structured data.
 */
function checkNoModels(instance: Instance,
                       keyword: StepDataKeyword,
                       messageFor: (names: readonly string[]) => string,
                       accept: ValidationAcceptor): void {
    const step = stepOf(instance);
    const names = structuredNamesOf(step?.[keyword].map(({ definition }) => definition?.ref) ?? []);
    if(step !== undefined && names.length > 0) {
        accept('error', messageFor(names), { node: step, property: keyword });
    }
}
