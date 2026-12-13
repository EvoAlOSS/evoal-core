import { isBaseDataDescription, type DataDescription } from '../../generated/ast.js';
import {
    CONSTRAINTS_MODULE,
    notCheckable,
    satisfied,
    violated,
    type AnnotationChecker,
    type CheckResult
} from '../annotation-checker.js';
import { boundariesOf } from '../data-descriptions.js';
import { configureRequirement } from './feature-requirements.js';

/** The representations with a fixed set of values, which are always bounded. */
const FINITE_REPRESENTATIONS: readonly string[] = ['boolean', 'enum'];

/**
 * `@RequiresBoundaries`: the selected data has a lower and/or an upper boundary, its own or that of its type.
 *   Boolean and enum data is always bounded. Structured data meets every requirement, since its attributes have
 *   their own boundaries, which the components that change them check.
 */
export const REQUIRES_BOUNDARIES: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.RequiresBoundaries`,
    configure: settings => {
        const lower = settings.valueOf('lower') === true;
        const upper = settings.valueOf('upper') === true;

        return configureRequirement(settings, data => checkBoundaries(data, lower, upper));
    }
};

/**
 * @param lower Whether the data needs a lower boundary.
 * @param upper Whether the data needs an upper boundary.
 */
function checkBoundaries(data: DataDescription, lower: boolean, upper: boolean): CheckResult {
    const isFinite = isBaseDataDescription(data) && FINITE_REPRESENTATIONS.includes(data.representation ?? '');
    if(!isBaseDataDescription(data) || isFinite) {
        return satisfied();
    }

    const requirement = `needs ${describeRequired(lower, upper)} for its data`;
    const boundaries = boundariesOf(data);
    if(boundaries.kind === 'invalid') {
        return violated(`${requirement}, but ${boundaries.message}`);
    }

    if(boundaries.kind === 'notComputable') {
        return notCheckable(boundaries.reason);
    }

    const missesLower = lower && boundaries.value.lower === undefined;
    const missesUpper = upper && boundaries.value.upper === undefined;
    if(!missesLower && !missesUpper) {
        return satisfied();
    }

    return violated(`${requirement}, but '${data.name}' has ${describeMissing(missesLower, missesUpper)}`);
}

/**
 * @returns The missing boundaries, e.g. `no upper boundary`.
 */
function describeMissing(missesLower: boolean, missesUpper: boolean): string {
    if(missesLower && missesUpper) {
        return 'neither a lower nor an upper boundary';
    }

    return missesLower ? 'no lower boundary' : 'no upper boundary';
}

/**
 * @returns The required boundaries, e.g. `a lower and an upper boundary`.
 */
function describeRequired(lower: boolean, upper: boolean): string {
    if(lower && upper) {
        return 'a lower and an upper boundary';
    }

    return lower ? 'a lower boundary' : 'an upper boundary';
}
