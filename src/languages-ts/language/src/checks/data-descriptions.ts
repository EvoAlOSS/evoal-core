import {
    isArrayType,
    isEnumDataDescription,
    isIntType,
    isTypedBaseDataDescription,
    isUntypedBaseDataDescription,
    type AttributeDefinition,
    type BaseDataDescription,
    type DataDescription,
    type DataTypeTypeDefinition,
    type EnumDefinition,
    type Instance,
    type ScaleType
} from '../generated/ast.js';
import { computed, incomplete, invalid, type Evaluation } from '../interpreter/evaluation.js';
import { isNumber, LARGEST_INT, SMALLEST_INT, textOfReal, toDouble } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { LOWER_BOUNDARY } from './annotations/lower-boundary.js';
import { UPPER_BOUNDARY } from './annotations/upper-boundary.js';
import { Settings } from './settings.js';

/** A boundary of data. */
export interface Bound {
    readonly value: number;

    /** Whether the boundary itself is a valid value. */
    readonly isInclusive: boolean;
}

/** The boundaries of data. A missing side is unbounded. */
export interface Boundaries {
    readonly lower?: Bound;
    readonly upper?: Bound;
}

/** A choice of one of two boundaries. */
type Choice = (first: Bound, second: Bound) => Bound;

/**
 * @param attribute An integer or real attribute of a DL type, or an array of them.
 * @param ofData The boundaries of the data whose boundaries the attribute keeps.
 * @returns The boundaries of the values of the attribute as Java's `DataReferences`: its own and those of the data, the
 *   tighter one on each side. For an integer, they are rounded inwards to whole numbers as `lowestWhole` and
 *   `highestWhole` of Java's `FeatureBoundaries.Boundaries` do, and cut to the range of `int`.
 *   They are incomplete if a boundary of the attribute is no number, and `undefined` if they leave no value.
 */
export function dependentBoundariesOf(attribute: AttributeDefinition,
                                      ofData: Boundaries): Evaluation<Boundaries | undefined> {
    const own = boundariesIn(attribute.constraints);
    if(own === undefined) {
        return incomplete(`a boundary of '${attribute.name}' is no number`);
    }

    const combined = {
        lower: choose(own.lower, ofData.lower, tighterLower),
        upper: choose(own.upper, ofData.upper, tighterUpper)
    };
    const elementType = isArrayType(attribute.type) ? attribute.type.elements : attribute.type;
    const boundaries = isIntType(elementType) ? inRangeOfInt(toWholeNumbers(combined)) : combined;

    return computed(isContradicting(boundaries) ? undefined : boundaries);
}

/**
 * @returns The boundaries of the data as Java's `BoundaryExtractor`: its own and those of its type, the tighter one on
 *   each side. For integer data, the boundaries of the type are rounded inwards to whole numbers, e.g. `-273.15` to
 *   `-273`, with the static `lowestWhole` and `highestWhole` of Java's `FeatureBoundaries.Boundaries`. They are invalid
 *   if they contradict each other.
 */
export function boundariesOf(data: BaseDataDescription): Evaluation<Boundaries> {
    const own = boundariesIn(data.constraints);
    if(own === undefined) {
        return incomplete(`a boundary of '${data.name}' is no number`);
    }

    const typeReference = isTypedBaseDataDescription(data) || isEnumDataDescription(data) ? data.type : undefined;
    const type: DataTypeTypeDefinition | EnumDefinition | undefined = typeReference?.ref;
    if(typeReference !== undefined && type === undefined) {
        return incomplete(`the type of '${data.name}' links to nothing`);
    }

    const ofType = boundariesIn(type?.constraints ?? []);
    if(ofType === undefined) {
        return incomplete(`a boundary of the type of '${data.name}' is no number`);
    }

    const forData = data.representation === 'integer' ? toWholeNumbers(ofType) : ofType;
    const boundaries = {
        lower: choose(own.lower, forData.lower, tighterLower),
        upper: choose(own.upper, forData.upper, tighterUpper)
    };

    return isContradicting(boundaries)
           ? invalid(`The boundaries of data '${data.name}' are contradicting: lower ${describe(boundaries.lower)}, `
                     + `upper ${describe(boundaries.upper)}.`)
           : computed(boundaries);
}

/**
 * @returns The scale of the data, that of its type for typed data and that of its enum for enum data, nominal for data
 *   without a scale, or `undefined` if the type links to nothing.
 */
export function scaleOf(data: DataDescription): ScaleType | undefined {
    if(isTypedBaseDataDescription(data) || isEnumDataDescription(data)) {
        const type = data.type?.ref;

        return type === undefined ? undefined : type.scale ?? 'nominal';
    }

    return isUntypedBaseDataDescription(data) ? data.scale ?? 'nominal' : 'nominal';
}

/**
 * @returns The tightest boundaries of the annotations, `undefined` if one of them is no number.
 */
function boundariesIn(annotations: readonly Instance[]): Boundaries | undefined {
    const lower = boundsIn(annotations, LOWER_BOUNDARY.annotation);
    const upper = boundsIn(annotations, UPPER_BOUNDARY.annotation);
    const isComplete = [...lower, ...upper].every(bound => bound !== undefined);
    if(!isComplete) {
        return undefined;
    }

    return {
        lower: (lower as Bound[]).reduce<Bound | undefined>((first, second) => choose(first, second, tighterLower),
                                                            undefined),
        upper: (upper as Bound[]).reduce<Bound | undefined>((first, second) => choose(first, second, tighterUpper),
                                                            undefined)
    };
}

/**
 * @param type The qualified name of the annotation type.
 * @returns The boundary of each annotation of the type, `undefined` for one that is no number.
 */
function boundsIn(annotations: readonly Instance[], type: string): (Bound | undefined)[] {
    return annotations.filter(annotation => annotation.definition?.ref !== undefined)
                      .filter(annotation => qualifiedNameOf(annotation.definition!.ref!) === type)
                      .map(boundOf);
}

/**
 * @returns The boundary of the annotation, `undefined` if it is no number.
 */
function boundOf(annotation: Instance): Bound | undefined {
    const settings = new Settings(annotation);
    const boundary = settings.valueOf('boundary');
    if(!settings.isComplete() || boundary === undefined || !isNumber(boundary)) {
        return undefined;
    }

    return { value: toDouble(boundary), isInclusive: settings.valueOf('inclusive') !== false };
}

/**
 * @returns The boundary that the choice prefers, or the one that exists.
 */
function choose(first: Bound | undefined, second: Bound | undefined, choice: Choice): Bound | undefined {
    if(first === undefined || second === undefined) {
        return first ?? second;
    }

    return choice(first, second);
}

/**
 * @returns The boundary as the message of Java writes it.
 */
function describe(bound: Bound | undefined): string {
    return bound === undefined ? '' : `Bound[value=${textOfReal(bound.value)}, inclusive=${bound.isInclusive}]`;
}

/**
 * @returns The whole boundaries cut to the range of `int`.
 */
function inRangeOfInt({ lower, upper }: Boundaries): Boundaries {
    return {
        lower: choose(lower, { value: SMALLEST_INT, isInclusive: true }, tighterLower),
        upper: choose(upper, { value: LARGEST_INT, isInclusive: true }, tighterUpper)
    };
}

/**
 * @returns Whether no value lies between the boundaries.
 */
function isContradicting({ lower, upper }: Boundaries): boolean {
    if(lower === undefined || upper === undefined) {
        return false;
    }

    const isSameValueExcluded = lower.value === upper.value && !(lower.isInclusive && upper.isInclusive);

    return lower.value > upper.value || isSameValueExcluded;
}

/**
 * @returns The larger boundary, the one that excludes its value for equal ones.
 */
function tighterLower(first: Bound, second: Bound): Bound {
    if(first.value !== second.value) {
        return first.value > second.value ? first : second;
    }

    return first.isInclusive ? second : first;
}

/**
 * @returns The smaller boundary, the one that excludes its value for equal ones.
 */
function tighterUpper(first: Bound, second: Bound): Bound {
    if(first.value !== second.value) {
        return first.value < second.value ? first : second;
    }

    return first.isInclusive ? second : first;
}

/**
 * @returns The boundaries rounded inwards to the nearest whole numbers that are valid, e.g. above 2 to at least 3, as
 *   the static `lowestWhole` and `highestWhole` of Java's `FeatureBoundaries.Boundaries` do. Both are included.
 */
export function toWholeNumbers({ lower, upper }: Boundaries): Boundaries {
    return {
        lower: lower === undefined ? undefined : wholeBound(lower, Math.ceil(lower.value), 1),
        upper: upper === undefined ? undefined : wholeBound(upper, Math.floor(upper.value), -1)
    };
}

/**
 * @param rounded The boundary rounded inwards.
 * @param inwards The step to the next whole number inwards, for a boundary that excludes the rounded one.
 */
function wholeBound(bound: Bound, rounded: number, inwards: 1 | -1): Bound {
    const isExcluded = rounded === bound.value && !bound.isInclusive;

    return { value: isExcluded ? rounded + inwards : rounded, isInclusive: true };
}
