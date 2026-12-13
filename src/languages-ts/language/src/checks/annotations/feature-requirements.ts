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
    type InvalidAnnotation
} from '../annotation-checker.js';
import type { Settings } from '../settings.js';

/** Checks whether a selected data meets the requirement. */
export type DataCheck = (data: DataDescription) => CheckResult;

/**
 * Evaluates the path in the `features` of a requirement, e.g. of `@RequiresScale`, and checks each data that it
 *   selects. The path starts at the annotated instance, or at the data of an argument for an annotation on a
 *   parameter, e.g. `features := path "."` for the data itself.
 */
export function configureRequirement(settings: Settings, check: DataCheck): ConfiguredChecker | InvalidAnnotation {
    const path = settings.pathOf('features');
    if(path === undefined) {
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

        const results = starts.map(start => checkFrom(start, path, context, check));

        return results.find(result => result.kind !== 'satisfied') ?? satisfied();
    });
}

/**
 * @returns The result for the data that the path selects from the node: that of the first data that does not meet
 *   the requirement.
 */
function checkFrom(start: AstNode, path: string, context: CheckContext, check: DataCheck): CheckResult {
    const selection = evaluatePath(path, start, context.knownTypes);
    if(selection.kind === 'invalid') {
        return violated(`has an invalid 'features' path: ${selection.message}`);
    }

    if(selection.kind === 'notComputable') {
        return notCheckable(selection.reason);
    }

    for(const selected of selection.value) {
        const result = isDataDescription(selected)
                       ? check(selected)
                       : violated(`selects ${textOfValue(selected)} with 'features' path "${path}", which is no data`);
        if(result.kind !== 'satisfied') {
            return result;
        }
    }

    return satisfied();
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
