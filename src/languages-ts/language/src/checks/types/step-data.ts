import type { AstNode, ValidationAcceptor } from 'langium';

import {
    isConcreteStep,
    isDataDescription,
    type ConcreteStep,
    type Expression,
    type Instance
} from '../../generated/ast.js';
import type { Value } from '../../interpreter/values.js';
import { Settings } from '../settings.js';

/** The data of a step, as `reads [...]` or `writes [...]` names it. */
export type StepDataKeyword = 'reads' | 'writes';

/** What a step does with the data of the list, for the messages. */
const PARTICIPLES: Readonly<Record<StepDataKeyword, string>> = { reads: 'read', writes: 'written' };

/** A place of a component that names data, e.g. an attribute or the `variable` of a nested instance. */
export interface PlacedData {
    /** The place for the messages, e.g. `'size'` or `sequence 2`. */
    readonly place: string;

    /** The value of the place, data if it names one. */
    readonly data: Value | undefined;

    /** The node that gets the error, `undefined` for a place that the file does not set. */
    readonly node: AstNode | undefined;
}

/**
 * Reports each attribute of the component of a step whose data the step does not read or write, and each that names
 *   the same data as an attribute before it. The messages are those of Java. A path cannot reach the step from its
 *   component, so no annotation can express the rule.
 *
 * @param instance The component of the step.
 * @param component The name of the component's type, e.g. `tree-measures`.
 * @param attributes The names of the attributes with the data, in the order in which Java reads them.
 */
export function checkStepData(instance: Instance,
                              component: string,
                              attributes: readonly string[],
                              keyword: StepDataKeyword,
                              accept: ValidationAcceptor): void {
    const settings = new Settings(instance);
    const places = attributes.map(attribute => ({
        place: `'${attribute}'`,
        data: settings.valueOf(attribute),
        node: valueNodeOf(instance, attribute)
    }));
    checkPlacedData(instance, component, places, keyword, accept);
}

/**
 * Reports each place of the component of a step whose data the step does not read or write, and each that names the
 *   same data as a place before it, as {@link checkStepData} does for attributes.
 *
 * @param instance The component of the step.
 * @param component The name of the component's type, e.g. `sequence-generator`.
 * @param places The places with the data, in the order in which Java reads them.
 */
export function checkPlacedData(instance: Instance,
                                component: string,
                                places: readonly PlacedData[],
                                keyword: StepDataKeyword,
                                accept: ValidationAcceptor): void {
    const step = stepOf(instance);
    if(step === undefined) {
        return;
    }

    const known = namesOf(step, keyword);
    const previous = new Map<string, string>();
    for(const { place, data, node } of places) {
        if(!isDataDescription(data) || data.name === undefined || node === undefined) {
            continue;
        }

        const name = data.name;
        const other = previous.get(name);
        if(other !== undefined) {
            accept('error', capitalised(`${other} and ${place} of '${component}' name the same data '${name}'.`),
                   { node });
            continue;
        }

        previous.set(name, place);
        if(known !== undefined && !known.has(name)) {
            accept('error',
                   `The data '${name}' of ${place} is not ${PARTICIPLES[keyword]} by the step '${component}'. `
                   + `Add it to its ${keyword}.`,
                   { node });
        }
    }
}

/**
 * @returns The names of the data that the step reads or writes, `undefined` if one of them links to nothing: it can
 *   be the missing one, misspelled.
 */
export function namesOf(step: ConcreteStep, keyword: StepDataKeyword): ReadonlySet<string> | undefined {
    const names = step[keyword].map(reference => reference.definition?.ref?.name);

    return names.every(name => name !== undefined) ? new Set(names as string[]) : undefined;
}

/**
 * @returns The step with the component, `undefined` if the instance is no component of a step.
 */
export function stepOf(instance: Instance): ConcreteStep | undefined {
    const container = instance.$container;

    return isConcreteStep(container) ? container : undefined;
}

/**
 * @returns The expression that the instance itself gives the attribute, not a default of the DL, which is in another
 *   file.
 */
export function valueNodeOf(instance: Instance, attribute: string): Expression | undefined {
    return instance.attributes.find(({ definition }) => definition?.ref?.name === attribute)?.value;
}

/**
 * @returns The message with an uppercase first letter, e.g. for a place at its start.
 */
function capitalised(message: string): string {
    return message.charAt(0).toUpperCase() + message.slice(1);
}
