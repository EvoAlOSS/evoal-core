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
const DATA_ATTRIBUTES = ['groups', 'strata'];

/**
 * The data of a split scheme: `groups` and `strata` name different data, and data that the rows have. The rows of a
 *   `write` have the data of the steps of its pipelines, those of the step `'split-writer'` the data that the step
 *   reads.
 */
export const SPLIT_SCHEME_DATA: TypeChecker = {
    type: SPLIT_SCHEME,
    check: (instance, accept) => {
        const place = placeOf(instance);
        if(place === undefined) {
            return;
        }

        const component = instance.definition?.ref?.name ?? 'split-scheme';
        const known = place.data;
        const settings = new Settings(instance);
        const previous = new Map<string, string>();
        for(const attribute of DATA_ATTRIBUTES) {
            const data = settings.valueOf(attribute);
            const node = valueNodeOf(instance, attribute);
            if(!isDataDescription(data) || data.name === undefined || node === undefined) {
                continue;
            }

            const other = previous.get(data.name);
            if(other !== undefined) {
                accept('error', `'${other}' and '${attribute}' of '${component}' name the same data '${data.name}'.`,
                       { node });
                continue;
            }

            previous.set(data.name, attribute);
            if(known !== undefined && !known.has(data.name)) {
                accept('error', `The data '${data.name}' of '${attribute}' ${place.missing}`, { node });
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

function isNumberValue(value: Value | undefined): value is NumberValue {
    return value !== undefined && isNumber(value);
}

/**
 * @returns Where the scheme divides rows: the data that the rows have, `undefined` if it is not known, and the end
 *   of the message for data that they lack. A scheme in a constant has no place.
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
