import { isBaseDataDescription, isEnumLiteralDefinition, type DataDescription } from '../../generated/ast.js';
import { isList } from '../../interpreter/values.js';
import type { Settings } from '../settings.js';
import { listOf } from './lists.js';

/** The data that an annotation is for. */
export interface DataFilter {
    /** The names of the representations for a message, e.g. `real and integer`, `undefined` for all data. */
    readonly description?: string;

    accepts(data: DataDescription): boolean;
}

/** All data, for an annotation without `'applies-to'`. */
const ALL_DATA: DataFilter = { accepts: () => true };

/**
 * @returns The data that the annotation is for: the data with one of the representations in `'applies-to'`, or all data
 *   if the annotation does not set it. Structured data has no representation. It is `undefined` for an empty or a
 *   wrong list, whose error another check reports.
 */
export function dataFilterOf(settings: Settings): DataFilter | undefined {
    if(settings.expressionOf('applies-to') === undefined) {
        return ALL_DATA;
    }

    const representations = representationsIn(settings, 'applies-to');
    if(representations.length === 0) {
        return undefined;
    }

    return {
        description: listOf(representations),
        accepts: data => representations.includes(representationOf(data) ?? '')
    };
}

/**
 * @param attribute The name of an attribute with an array of the enum `representation`.
 * @returns The names of the representations, e.g. `real`, none for an empty or a wrong array.
 */
export function representationsIn(settings: Settings, attribute: string): string[] {
    const value = settings.valueOf(attribute);
    const literals = value !== undefined && isList(value) ? value.filter(isEnumLiteralDefinition) : [];

    return literals.map(literal => literal.name)
                   .filter(name => name !== undefined);
}

/**
 * @returns The representation of the data, e.g. `real`, or `undefined` for structured data.
 */
export function representationOf(data: DataDescription): string | undefined {
    return isBaseDataDescription(data) ? data.representation : undefined;
}
