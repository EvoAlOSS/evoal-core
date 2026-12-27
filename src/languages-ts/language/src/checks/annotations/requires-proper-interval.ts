import {
    isBaseDataDescription,
    isEnumDataDescription,
    type DataDescription,
    type EnumDataDescription
} from '../../generated/ast.js';
import { textOfReal } from '../../interpreter/values.js';
import {
    CONSTRAINTS_MODULE,
    notCheckable,
    satisfied,
    violated,
    type AnnotationChecker,
    type CheckResult
} from '../annotation-checker.js';
import { boundariesOf, toWholeNumbers, type Bound } from '../data-descriptions.js';
import { configureRequirement } from './feature-requirements.js';

/** The requirement in the messages. */
const REQUIREMENT = 'needs data with more than one value';

/**
 * `@RequiresProperInterval`: the selected data has more than one value. Data with a lower and an upper boundary, its
 *   own or that of its type, needs a smallest valid value below the largest one, as `lowest()` and `highest()` of
 *   Java's `FeatureBoundaries.Boundaries` compute them, and whole numbers for integer data. Data with one boundary or
 *   none, boolean, string and structured data meet it. Enum data needs at least two literals.
 */
export const REQUIRES_PROPER_INTERVAL: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.RequiresProperInterval`,
    configure: settings => configureRequirement(settings, checkInterval)
};

function checkInterval(data: DataDescription): CheckResult {
    if(isEnumDataDescription(data)) {
        return checkLiterals(data);
    }

    const isNumber = isBaseDataDescription(data) && ['real', 'integer'].includes(data.representation ?? '');
    if(!isBaseDataDescription(data) || !isNumber) {
        return satisfied();
    }

    const boundaries = boundariesOf(data);
    if(boundaries.kind === 'invalid') {
        return violated(`${REQUIREMENT}, but ${boundaries.message}`);
    }

    if(boundaries.kind === 'notComputable') {
        return notCheckable(boundaries.reason);
    }

    const isWhole = data.representation === 'integer';
    const { lower, upper } = isWhole ? toWholeNumbers(boundaries.value) : boundaries.value;
    if(lower === undefined || upper === undefined) {
        return satisfied();
    }

    // whole boundaries are included
    const lowest = isWhole ? lower.value : lowestReal(lower);
    const highest = isWhole ? upper.value : highestReal(upper);
    if(lowest < highest) {
        return satisfied();
    }

    const value = isWhole ? String(lowest) : textOfReal(lowest);
    const none = isWhole ? 'no whole number' : 'no value';
    const values = lowest === highest ? `only the value ${value}` : none;

    return violated(`${REQUIREMENT}, but '${data.name}' has ${values} between its boundaries`);
}

/**
 * @returns The result for enum data: satisfied with at least two literals.
 */
function checkLiterals(data: EnumDataDescription): CheckResult {
    const definition = data.type.ref;
    if(definition === undefined) {
        return notCheckable(`the enum of '${data.name}' links to nothing`);
    }

    if(definition.literals.length > 1) {
        return satisfied();
    }

    return violated(`${REQUIREMENT}, but the enum '${definition.name}' of '${data.name}' has only one literal`);
}

/**
 * @returns The smallest real within the lower boundary: the boundary if it is included, else the next larger double.
 */
function lowestReal({ value, isInclusive }: Bound): number {
    return isInclusive ? value : nextAfter(value, Infinity);
}

/**
 * @returns The largest real within the upper boundary: the boundary if it is included, else the next smaller double.
 */
function highestReal({ value, isInclusive }: Bound): number {
    return isInclusive ? value : nextAfter(value, -Infinity);
}

/**
 * @returns The double next to the value in the direction, as Java's `Math.nextUp` and `Math.nextDown`.
 */
function nextAfter(value: number, direction: number): number {
    if(Number.isNaN(value) || value === direction) {
        return value;
    }

    if(value === 0) {
        return direction > 0 ? Number.MIN_VALUE : -Number.MIN_VALUE;
    }

    const buffer = new Float64Array([value]);
    const bits = new BigInt64Array(buffer.buffer);
    const isAway = (value > 0) === (direction > value);
    bits[0] += isAway ? 1n : -1n;

    return buffer[0];
}
