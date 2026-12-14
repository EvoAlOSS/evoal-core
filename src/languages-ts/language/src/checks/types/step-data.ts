import type { ValidationAcceptor } from 'langium';

import {
    isConcreteStep,
    isDataDescription,
    type ConcreteStep,
    type Expression,
    type Instance
} from '../../generated/ast.js';
import { Settings } from '../settings.js';

/** The data of a step, as `reads [...]` or `writes [...]` names it. */
export type StepDataKeyword = 'reads' | 'writes';

/** What a step does with the data of the list, for the messages. */
const PARTICIPLES: Readonly<Record<StepDataKeyword, string>> = { reads: 'read', writes: 'written' };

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
    const step = stepOf(instance);
    if(step === undefined) {
        return;
    }

    const known = namesOf(step, keyword);
    const settings = new Settings(instance);
    const previous = new Map<string, string>();
    for(const attribute of attributes) {
        const data = settings.valueOf(attribute);
        const node = valueNodeOf(instance, attribute);
        if(!isDataDescription(data) || data.name === undefined || node === undefined) {
            continue;
        }

        const name = data.name;
        const other = previous.get(name);
        if(other !== undefined) {
            accept('error', `'${other}' and '${attribute}' of '${component}' name the same data '${name}'.`, { node });
            continue;
        }

        previous.set(name, attribute);
        if(known !== undefined && !known.has(name)) {
            accept('error',
                   `The data '${name}' of '${attribute}' is not ${PARTICIPLES[keyword]} by the step '${component}'. `
                   + `Add it to its ${keyword}.`,
                   { node });
        }
    }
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
 * @returns The names of the data that the step reads or writes, `undefined` if one of them links to nothing: it can
 *   be the missing one, misspelled.
 */
function namesOf(step: ConcreteStep, keyword: StepDataKeyword): ReadonlySet<string> | undefined {
    const names = step[keyword].map(reference => reference.definition?.ref?.name);

    return names.every(name => name !== undefined) ? new Set(names as string[]) : undefined;
}
