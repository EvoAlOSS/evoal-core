import type { AstNode } from 'langium';

import { isDataDescription, isInstance, type DataDescription } from '../../generated/ast.js';
import { evaluateCompletePath } from '../../interpreter/path-evaluator.js';
import { parsePath, type Path } from '../../interpreter/path-parser.js';
import { isList, type Value } from '../../interpreter/values.js';
import {
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    violated,
    type CheckContext,
    type InvalidAnnotation,
    type NotCheckable,
    type Violated
} from '../annotation-checker.js';
import type { Settings } from '../settings.js';

/** Why an annotation whose paths start at an instance is invalid anywhere else, e.g. on a parameter of a `def`. */
export const NOT_ON_A_TYPE = 'It has to be on a type, since its paths start at an instance of the type.';

/** What a path selects. */
export interface Selected<V> {
    readonly kind: 'selected';
    readonly values: readonly V[];
}

/** A path in an attribute of an annotation, e.g. in the `entries` of `@RequiresOneEntryPerData`. */
export class AnnotationPath {
    readonly kind = 'path';

    /**
     * @param attribute The name of the attribute.
     * @param text The text of the path.
     * @param path The parsed text.
     */
    constructor(private readonly attribute: string, readonly text: string, private readonly path: Path) {
    }

    /**
     * @returns What the path selects for a message: its attributes from the last to the first one, e.g. `'step-size'
     *   of 'number-neighbours'`, since a list can come from a default that is not in the file. A path with other
     *   steps, e.g. a union, is written as it is.
     */
    describe(): string {
        const steps = this.path.kind === 'sequence' ? this.path.steps : [this.path];
        const names = steps.flatMap(step => step.kind === 'child' ? [`'${step.name}'`] : []);
        const isPlain = names.length > 0
                        && steps.every(step => step.kind === 'child' || step.kind === 'typeFilter');

        return isPlain ? names.toReversed().join(' of ') : `path "${this.text}"`;
    }

    /**
     * @returns What the path selects from the node, with each element of a list, also of a constant list, which a path
     *   selects as one value. It is not checkable if one of them is not known.
     */
    select(start: AstNode, context: CheckContext): NotCheckable | Selected<Value> | Violated {
        const selection = evaluateCompletePath(this.text, start, context.knownTypes);
        switch(selection.kind) {
            case 'invalid': return violated(`has an invalid '${this.attribute}' path: ${selection.message}`);
            case 'notComputable': return notCheckable(selection.reason);
            case 'value': return { kind: 'selected', values: selection.value.flatMap(elementsOf) };
        }
    }

    /**
     * @returns The data that the path selects from the entry. It is not checkable if the data is not known, e.g. since
     *   the entry has a wrong type, which is reported already.
     */
    selectData(entry: Value, context: CheckContext): NotCheckable | Selected<DataDescription> | Violated {
        const selection = isInstance(entry) ? this.select(entry, context) : notCheckable('an entry is no instance');
        if(selection.kind !== 'selected') {
            return selection;
        }

        const data = selection.values.filter(isDataDescription);
        const isKnown = data.length > 0 && data.length === selection.values.length;

        return isKnown ? { kind: 'selected', values: data } : notCheckable('the data of an entry is not known');
    }
}

/**
 * @param attribute The name of an attribute of the annotation that holds a path.
 * @returns The path. The annotation is invalid if the path has a syntax error, or if it is missing, which the types
 *   report.
 */
export function pathIn(settings: Settings, attribute: string): AnnotationPath | InvalidAnnotation {
    const text = settings.pathOf(attribute);
    if(text === undefined) {
        return REPORTED_ELSEWHERE;
    }

    const parsed = parsePath(text);
    switch(parsed.kind) {
        case 'invalid': return invalidAnnotation(parsed.message);
        case 'notComputable': return REPORTED_ELSEWHERE;
        case 'value': return new AnnotationPath(attribute, text, parsed.value);
    }
}

/**
 * @returns The path as {@link pathIn}, or `undefined` if the annotation does not set the attribute.
 */
export function optionalPathIn(settings: Settings, attribute: string): AnnotationPath | InvalidAnnotation | undefined {
    return settings.expressionOf(attribute) === undefined ? undefined : pathIn(settings, attribute);
}

/**
 * @returns The elements of a list, also those of the lists in it, or the value itself if it is no list.
 */
function elementsOf(value: Value): readonly Value[] {
    return isList(value) ? value.flatMap(elementsOf) : [value];
}
