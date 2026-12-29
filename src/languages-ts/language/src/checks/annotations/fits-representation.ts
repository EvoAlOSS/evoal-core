import {
    isEnumDataDescription,
    isEnumDefinition,
    isEnumLiteralDefinition,
    isInstance,
    type DataDescription,
    type EnumDefinition,
    type Instance
} from '../../generated/ast.js';
import { fitsInt, isNumber, textOfValue, type Value } from '../../interpreter/values.js';
import { isSameDefinition } from '../../types/evoal-type.js';
import {
    configured,
    CONSTRAINTS_MODULE,
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type AnnotationChecker,
    type CheckContext,
    type CheckResult
} from '../annotation-checker.js';
import { NOT_ON_A_TYPE, optionalPathIn, pathIn, type AnnotationPath } from './annotation-path.js';
import { dataFilterOf, representationOf, type DataFilter } from './representations.js';

/** The settings of the annotation. */
interface Requirement {
    readonly data: AnnotationPath;
    readonly entries?: AnnotationPath;
    readonly filter: DataFilter;
    readonly value: AnnotationPath;
}

/** What the values of data have to be. */
interface Expectation {
    /** What the data needs for a message, e.g. `real data needs a number`. */
    readonly description: string;

    accepts(value: Value): boolean;
}

/** What the values of the data have to be, by its representation. Those of an enum depend on the enum. */
const EXPECTATIONS: ReadonlyMap<string | undefined, Expectation> = new Map<string | undefined, Expectation>([
    ['boolean', {
        description: 'boolean data needs true or false',
        accepts: value => typeof value === 'boolean'
    }],
    ['integer', {
        description: 'integer data needs a whole number in the range of a Java int',
        accepts: value => isNumber(value) && fitsInt(value)
    }],
    ['real', { description: 'real data needs a number', accepts: isNumber }],
    ['string', { description: 'string data needs a string', accepts: value => typeof value === 'string' }]
]);

/**
 * `@FitsRepresentation` on a type: the value of each entry fits the data of the entry. Without `entries`, the annotated
 *   instance is the entry. Structured data accepts every value. Nothing is reported as long as the data or the value of
 *   an entry is not known.
 */
export const FITS_REPRESENTATION: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.FitsRepresentation`,
    configure: settings => {
        if(!settings.isOnType()) {
            return invalidAnnotation(NOT_ON_A_TYPE);
        }

        const entries = optionalPathIn(settings, 'entries');
        if(entries?.kind === 'invalid') {
            return entries;
        }

        const data = pathIn(settings, 'data');
        if(data.kind === 'invalid') {
            return data;
        }

        const value = pathIn(settings, 'value');
        if(value.kind === 'invalid') {
            return value;
        }

        const filter = dataFilterOf(settings);

        return filter === undefined
               ? REPORTED_ELSEWHERE
               : configured((instance, context) => check(instance, { data, entries, filter, value }, context));
    }
};

/**
 * Checks the entries of the annotated instance.
 *
 * @returns The first violation, but only if the data and the values of all entries are known.
 */
function check(instance: Value, requirement: Requirement, context: CheckContext): CheckResult {
    if(!isInstance(instance)) {
        return notCheckable('it is only known during the run');
    }

    const entries = requirement.entries?.select(instance, context) ?? { kind: 'selected', values: [instance] };
    if(entries.kind !== 'selected') {
        return entries;
    }

    const results = entries.values.map(entry => checkEntry(entry, instance, requirement, context));

    return results.find(result => result.kind === 'notCheckable')
           ?? results.find(result => result.kind === 'violated')
           ?? satisfied();
}

/**
 * Checks the values of an entry against its data.
 */
function checkEntry(entry: Value, instance: Instance, requirement: Requirement, context: CheckContext): CheckResult {
    const selected = requirement.data.selectData(entry, context);
    if(selected.kind !== 'selected') {
        return selected;
    }

    const data = selected.values.filter(requirement.filter.accepts);
    if(data.length === 0) {
        return satisfied();
    }

    // the data is known only for an instance
    const node = entry as Instance;
    if(!context.hasWellTypedValues(node)) {
        return notCheckable('a value of an entry has a wrong type');
    }

    const values = requirement.value.select(node, context);
    if(values.kind !== 'selected') {
        return values;
    }

    if(values.values.length === 0) {
        return notCheckable('the value of an entry is not known');
    }

    for(const current of data) {
        const expectation = expectationOf(current);
        if(expectation === undefined) {
            return notCheckable(`the type of '${current.name}' links to nothing`);
        }

        const wrong = values.values.find(value => !expectation.accepts(value));
        if(wrong !== undefined) {
            const list = requirement.entries === undefined ? '' : ` in ${requirement.entries.describe()}`;
            const problem = `has the value ${describe(wrong)}${list} for '${current.name}'`;

            return violated(`${problem}, but ${expectation.description}`, node === instance ? undefined : node);
        }
    }

    return satisfied();
}

/**
 * @returns The value for a message, e.g. `1.5`, `"red"` or `'colour.red'`.
 */
function describe(value: Value): string {
    if(typeof value === 'string') {
        return `"${value}"`;
    }

    const definition = enumOf(value);

    return definition === undefined || !isEnumLiteralDefinition(value)
           ? textOfValue(value)
           : `'${definition.name}.${value.name}'`;
}

/**
 * @returns The enum of the literal, `undefined` for another value.
 */
function enumOf(value: Value): EnumDefinition | undefined {
    const container = isEnumLiteralDefinition(value) ? value.$container : undefined;

    return isEnumDefinition(container) ? container : undefined;
}

/**
 * @returns What the values of the data have to be, or `undefined` if its enum links to nothing.
 */
function expectationOf(data: DataDescription): Expectation | undefined {
    if(isEnumDataDescription(data)) {
        const definition = data.type?.ref;

        return definition === undefined ? undefined : literalOf(definition);
    }

    return EXPECTATIONS.get(representationOf(data)) ?? { description: 'it accepts every value', accepts: () => true };
}

/**
 * @returns The expectation of a literal of the enum.
 */
function literalOf(definition: EnumDefinition): Expectation {
    return {
        description: `data of the enum '${definition.name}' needs one of its literals`,
        accepts: value => {
            const actual = enumOf(value);

            return actual !== undefined && isSameDefinition(actual, definition);
        }
    };
}
