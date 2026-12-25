import type { AstNode } from 'langium';

import {
    isArrayExpression,
    isAttribute,
    isConcreteStep,
    isDataDescription,
    isInstance,
    isPipelineStep,
    isSplitWriteStatement,
    type ConcreteStep,
    type Instance,
    type PipelineDefinition,
    type SplitWriteStatement
} from '../../generated/ast.js';
import { isNumber, toDouble, type NumberValue, type Value } from '../../interpreter/values.js';
import { Settings } from '../settings.js';
import type { TypeChecker } from '../type-checker.js';
import { isShare, SHARE_TOLERANCE, SPLIT_SCHEME, sumMessage, twiceNamedFiles, valuesOf } from '../write-checks.js';
import { stepOf, valueNodeOf } from './step-data.js';

/** The attributes of a split scheme with data, in the order in which Java reads them. */
const DATA_ATTRIBUTES = ['groups', 'strata', 'features'];

/**
 * The data of a split scheme: `groups`, `strata` and `features` name different data, and data that the rows have.
 *   The rows of a `write` have the data of the steps of its pipelines, those of the step `'split-writer'` the data that
 *   the step reads. An attribute of type `array data` (`features`) names every data once, and each of its elements
 *   gets its own error. A scheme as it is written in a constant has no rows, so its data are only compared with each
 *   other there, and with the rows at each use of the constant (`constant-use-checks.ts`).
 */
export const SPLIT_SCHEME_DATA: TypeChecker = {
    type: SPLIT_SCHEME,
    check: (instance, accept) => {
        const place = placeOf(instance);
        const component = instance.definition?.ref?.name ?? 'split-scheme';
        const known = place?.data;
        const settings = new Settings(instance);
        const previous = new Map<string, string>();
        for(const attribute of DATA_ATTRIBUTES) {
            const inAttribute = new Set<string>();
            for(const { data, node } of namedData(instance, settings, attribute)) {
                if(inAttribute.has(data)) {
                    accept('error', `'${attribute}' of '${component}' names the data '${data}' twice.`, { node });
                    continue;
                }

                inAttribute.add(data);
                const other = previous.get(data);
                if(other !== undefined) {
                    accept('error', `'${other}' and '${attribute}' of '${component}' name the same data '${data}'.`,
                           { node });
                    continue;
                }

                previous.set(data, attribute);
                if(place !== undefined && known !== undefined && !known.has(data)) {
                    accept('error', `The data '${data}' of '${attribute}' ${place.missing}`, { node });
                }
            }
        }
    }
};

/**
 * The step `'split-writer'`: every target has a file of its own, and the shares that are known before the run add
 *   up to 1, as Java requires. The annotations of `'split-target'` check each share and the number of targets.
 */
export const SPLIT_WRITER: TypeChecker = {
    type: 'de.evoal.pipeline.io.split-writer',
    check: (instance, accept) => {
        const targets = valuesOf(new Settings(instance).valueOf('targets')).filter(isInstance);
        const node = valueNodeOf(instance, 'targets');
        const elements = isArrayExpression(node) ? node.values : [];
        const files = targets.map(target => ({ name: stringOf(new Settings(target).valueOf('filename')) }));
        for(const problem of twiceNamedFiles(files)) {
            const element = elements[problem.second] ?? node;
            if(element === undefined) {
                continue;
            }

            accept('error',
                   `The targets ${problem.first + 1} and ${problem.second + 1} of 'split-writer' are both `
                   + `"${problem.name}". Every target needs a file of its own.`,
                   { node: element });
        }

        const shares = targets.map(target => new Settings(target).valueOf('share'))
                              .filter(isNumberValue)
                              .map(toDouble);
        const areKnown = targets.length > 0 && shares.length === targets.length && shares.every(isShare);
        const sum = shares.reduce((total, share) => total + share, 0);
        if(areKnown && node !== undefined && Math.abs(sum - 1) > SHARE_TOLERANCE) {
            accept('error', sumMessage("The shares of the targets of 'split-writer'", sum), { node });
        }
    }
};

/**
 * @returns The data that the steps of the pipelines of the statement read or write, also of the pipelines that
 *   they include, `undefined` if a name links to nothing. Only these steps give the rows of the statement values.
 */
function dataOfPipelines(statement: SplitWriteStatement): ReadonlySet<string> | undefined {
    const names = new Set<string>();
    const visited = new Set<PipelineDefinition>();
    const pending = statement.pipelines.map(({ ref }) => ref);
    while(pending.length > 0) {
        const pipeline = pending.pop();
        if(pipeline === undefined) {
            // a pipeline that links to nothing can have the missing data
            return undefined;
        }

        if(visited.has(pipeline)) {
            continue;
        }

        visited.add(pipeline);
        for(const step of pipeline.steps) {
            if(isPipelineStep(step)) {
                pending.push(step.definition.ref);
                continue;
            }

            const references = isConcreteStep(step) ? [...step.reads, ...step.writes] : [];
            for(const { definition } of references) {
                const name = definition?.ref?.name;
                if(name === undefined) {
                    return undefined;
                }

                names.add(name);
            }
        }
    }

    return names;
}

/**
 * @returns The data that the step reads, `undefined` if a name links to nothing.
 */
function dataOfStep(step: ConcreteStep): ReadonlySet<string> | undefined {
    const names = step.reads.map(reference => reference.definition?.ref?.name);

    return names.every(name => name !== undefined) ? new Set(names as string[]) : undefined;
}

/**
 * @returns The data that the attribute of the scheme names, one or a list, each with the node of its error: the
 *   element of a written array, otherwise the value of the attribute.
 */
function namedData(instance: Instance, settings: Settings, attribute: string): { data: string; node: AstNode }[] {
    const node = valueNodeOf(instance, attribute);
    if(node === undefined) {
        return [];
    }

    const value = settings.valueOf(attribute);
    const values = Array.isArray(value) ? valuesOf(value) : [value];
    const elements = isArrayExpression(node) && node.values.length === values.length ? node.values : undefined;
    const result: { data: string; node: AstNode }[] = [];
    values.forEach((element, index) => {
        if(isDataDescription(element) && element.name !== undefined) {
            result.push({ data: element.name, node: elements?.[index] ?? node });
        }
    });

    return result;
}

function isNumberValue(value: Value | undefined): value is NumberValue {
    return value !== undefined && isNumber(value);
}

/**
 * @returns Where the scheme divides rows: the data that the rows have, `undefined` if it is not known, and the end
 *   of the message for data that they lack. A scheme as it is written in a constant has no place, only its copies at
 *   the uses of the constant.
 */
function placeOf(instance: Instance): { data: ReadonlySet<string> | undefined; missing: string } | undefined {
    const container = instance.$container;
    if(isSplitWriteStatement(container)) {
        return {
            data: dataOfPipelines(container),
            missing: "is read or written by no step of the pipelines of 'write', so its rows have no value of it."
        };
    }

    const owner = isAttribute(container) ? container.$container : undefined;
    const writer = isInstance(owner) ? owner : undefined;
    const step = writer === undefined ? undefined : stepOf(writer);
    if(writer === undefined || step === undefined) {
        return undefined;
    }

    return {
        data: dataOfStep(step),
        missing: `is not read by the step '${writer.definition?.ref?.name}'. Add it to its reads.`
    };
}

/**
 * @returns The text, `undefined` for any other value.
 */
function stringOf(value: Value | undefined): string | undefined {
    return typeof value === 'string' ? value : undefined;
}
