import { isList, isNumber, textOfValue, toDouble, type NumberValue, type Value } from '../../interpreter/values.js';
import {
    configured,
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type CheckResult,
    type ConfiguredChecker,
    type InvalidAnnotation
} from '../annotation-checker.js';
import type { Settings } from '../settings.js';

/**
 * The comparison that a valid number satisfies.
 */
export interface Comparison {
    readonly operator: string;
    accepts(value: number, boundary: number): boolean;
}

/**
 * Compares numbers with the `boundary` of `@LowerBoundary` or `@UpperBoundary`, for an array each of its
 *   elements, also of nested arrays.
 *
 * @param inclusive The comparison if the boundary itself is a valid number.
 * @param exclusive The comparison if it is not.
 */
export function configureBoundary(settings: Settings,
                                  inclusive: Comparison,
                                  exclusive: Comparison): ConfiguredChecker | InvalidAnnotation {
    const boundary = settings.valueOf('boundary');
    if(boundary === undefined) {
        return REPORTED_ELSEWHERE;
    }

    if(!isNumber(boundary)) {
        const text = textOfValue(boundary);

        return invalidAnnotation(`The boundary of a boundary annotation has to be a number, but is '${text}'.`);
    }

    const comparison = settings.valueOf('inclusive') === false ? exclusive : inclusive;

    return configured(value => checkValue(value, '', boundary, comparison));
}

/**
 * @param element The position of the number in the checked array, e.g. `[1][0]`, empty for the value itself.
 */
function checkNumber(value: NumberValue, element: string, boundary: NumberValue, comparison: Comparison): CheckResult {
    const isValid = comparison.accepts(toDouble(value), toDouble(boundary));
    if(isValid) {
        return satisfied();
    }

    const subject = element === '' ? 'is ' : `has the element ${element} = `;
    const requirement = `${comparison.operator} ${textOfValue(boundary)}`;

    return violated(`${subject}${textOfValue(value)}, but must be ${requirement}`);
}

/**
 * @param element The position of the value in the checked array, e.g. `[1][0]`, empty for the value itself.
 * @returns The result of the first element that is not valid, for an array.
 */
function checkValue(value: Value, element: string, boundary: NumberValue, comparison: Comparison): CheckResult {
    if(isNumber(value)) {
        return checkNumber(value, element, boundary, comparison);
    }

    if(!isList(value)) {
        return notCheckable('its value is only known during the run');
    }

    for(const [index, child] of value.entries()) {
        const result = checkValue(child, `${element}[${index}]`, boundary, comparison);
        if(result.kind !== 'satisfied') {
            return result;
        }
    }

    return satisfied();
}
