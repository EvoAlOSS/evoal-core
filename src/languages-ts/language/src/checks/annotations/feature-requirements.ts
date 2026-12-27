import type { AstNode } from 'langium';

import { isDataDescription, isInstance, type DataDescription } from '../../generated/ast.js';
import { evaluatePath } from '../../interpreter/path-evaluator.js';
import { parsePath } from '../../interpreter/path-parser.js';
import { isList, textOfValue, type Value } from '../../interpreter/values.js';
import {
    configured,
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type CheckContext,
    type CheckResult,
    type ConfiguredChecker,
    type InvalidAnnotation,
    type Violated
} from '../annotation-checker.js';
import type { Settings } from '../settings.js';
import { dataFilterOf, type DataFilter } from './representations.js';

/** Checks whether a selected data meets the requirement. */
export type DataCheck = (data: DataDescription) => CheckResult;

/**
 * Evaluates the path in the `features` of a requirement, e.g. of `@RequiresScale`, and checks each data that it
 *   selects. The path starts at the annotated instance, or at the data of an argument for an annotation on a
 *   parameter, e.g. `features := path "."` for the data itself. With `'applies-to'`, only data with one of its
 *   representations is checked.
 */
export function configureRequirement(settings: Settings, check: DataCheck): ConfiguredChecker | InvalidAnnotation {
    const path = settings.pathOf('features');
    const filter = dataFilterOf(settings);
    if(path === undefined || filter === undefined) {
        return REPORTED_ELSEWHERE;
    }

    const parsed = parsePath(path);
    if(parsed.kind === 'invalid') {
        return invalidAnnotation(parsed.message);
    }

    return configured((value, context) => {
        const starts = startsOf(value);
        if(starts.length === 0) {
            return notCheckable('it is only known during the run');
        }

        const results = starts.map(start => checkFrom(start, path, filter, context, check));

        return results.find(result => result.kind !== 'satisfied') ?? satisfied();
    });
}

/**
 * @param selected What the path selects, which is no data.
 * @param path The path in the `features` of a requirement.
 * @returns The violation of a path that has to select data.
 */
export function selectsNoData(selected: Value, path: string): Violated {
    return violated(`selects ${textOfValue(selected)} with 'features' path "${path}", which is no data`);
}

/**
 * @returns The result for the data that the path selects from the node: that of the first data that does not meet
 *   the requirement.
 */
function checkFrom(start: AstNode,
                   path: string,
                   filter: DataFilter,
                   context: CheckContext,
                   check: DataCheck): CheckResult {
    const selection = evaluatePath(path, start, context.knownTypes);
    if(selection.kind === 'invalid') {
        return violated(`has an invalid 'features' path: ${selection.message}`);
    }

    if(selection.kind === 'notComputable') {
        return notCheckable(selection.reason);
    }

    if(selection.note !== undefined) {
        context.warn(`has a 'features' ${selection.note}`);
    }

    for(const selected of selection.value) {
        const result = isDataDescription(selected)
                       ? checkData(selected, filter, check)
                       : selectsNoData(selected, path);
        if(result.kind !== 'satisfied') {
            return result;
        }
    }

    return satisfied();
}

/**
 * @returns The result for the data. Data that the annotation is not for meets the requirement.
 */
function checkData(data: DataDescription, filter: DataFilter, check: DataCheck): CheckResult {
    return filter.accepts(data) ? check(data) : satisfied();
}

/**
 * @returns Where the path starts: the annotated instance, the data of an argument or each data of an array, none if
 *   the value is only known during the run.
 */
function startsOf(value: Value): readonly AstNode[] {
    if(isInstance(value) || isDataDescription(value)) {
        return [value];
    }

    const elements = isList(value) ? value : [];

    return elements.every(isDataDescription) ? elements : [];
}
