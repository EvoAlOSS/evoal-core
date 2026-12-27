import { isDataDescription, isInstance } from '../../generated/ast.js';
import { evaluatePath } from '../../interpreter/path-evaluator.js';
import { parsePath } from '../../interpreter/path-parser.js';
import { textOfValue, type Value } from '../../interpreter/values.js';
import {
    configured,
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    violated,
    type CheckResult,
    type ConfiguredChecker,
    type InvalidAnnotation
} from '../annotation-checker.js';
import type { Settings } from '../settings.js';

/**
 * Evaluates the path in the `selection` of `@Requires` or `@Excludes` from the annotated instance. A path that selects
 *   nothing gives no warning, since both report or mean an empty selection.
 *
 * @param check Checks what the path selects.
 */
export function configureSelection(settings: Settings,
                                   check: (path: string, selected: readonly Value[]) => CheckResult)
                                   : ConfiguredChecker | InvalidAnnotation {
    const path = settings.pathOf('selection');
    if(path === undefined) {
        return REPORTED_ELSEWHERE;
    }

    const parsed = parsePath(path);
    if(parsed.kind === 'invalid') {
        return invalidAnnotation(parsed.message);
    }

    return configured((value, context) => {
        if(!isInstance(value)) {
            return notCheckable('it is only known during the run');
        }

        const selection = evaluatePath(path, value, context.knownTypes);
        switch(selection.kind) {
            case 'invalid': return violated(`has an invalid 'selection' path: ${selection.message}`);
            case 'notComputable': return notCheckable(selection.reason);
            case 'value': return check(path, selection.value);
        }
    });
}

/**
 * @returns The selected objects for a message, e.g. `'inertia-weight-mover', data 'x'`.
 */
export function describeSelection(selected: readonly Value[]): string {
    return selected.map(describeSelected)
                   .join(', ');
}

/**
 * @returns The selected object for a message.
 */
function describeSelected(selected: Value): string {
    if(isInstance(selected)) {
        return `'${selected.definition?.ref?.name}'`;
    }

    return isDataDescription(selected) ? `data '${selected.name}'` : textOfValue(selected);
}
