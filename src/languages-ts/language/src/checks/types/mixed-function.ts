import type { AstNode, ValidationAcceptor } from 'langium';

import {
    isAlgorithmInstance,
    isDataDescription,
    isInstance,
    isProblemInstance,
    type Instance,
    type ProblemInstance
} from '../../generated/ast.js';
import { isList } from '../../interpreter/values.js';
import { Settings } from '../settings.js';
import { OPTIMISATION_MODULE, type TypeChecker } from '../type-checker.js';

/** The start of each message, as in Java. */
const DOES_NOT_FIT = "The parts of the 'mixed-function' do not fit the optimisation space.";

/**
 * The parts of a `'mixed-function'` write different outputs, and together all outputs of the optimisation space, as
 *   `MixedFunction` of Java requires at the start of a run. An annotation cannot express it: a path selects each
 *   data once. That a part is no mixed function itself is an `@Excludes` in the DL.
 */
export const MIXED_FUNCTION: TypeChecker = {
    type: `${OPTIMISATION_MODULE}.mixed-function`,
    check: (instance, accept) => {
        const outputs = outputsOf(problemOf(instance));
        const parts = new Settings(instance).valueOf('parts');
        if(outputs === undefined || parts === undefined || !isList(parts)) {
            return;
        }

        const writers = new Map<string, number>();
        let isComplete = true;
        for(const [index, part] of parts.entries()) {
            const writes = isInstance(part) ? outputsWrittenBy(part) : undefined;
            if(writes === undefined) {
                isComplete = false;
                continue;
            }

            checkPart(part as Instance, index + 1, writes, outputs, writers, accept);
        }

        const unwritten = outputs.filter(output => !writers.has(output));
        if(isComplete && unwritten.length > 0) {
            const names = unwritten.map(name => `'${name}'`)
                                   .join(', ');
            accept('error', `${DOES_NOT_FIT} No part writes ${names}.`, { node: instance, property: 'definition' });
        }
    }
};

/**
 * Reports each data that the part writes and that is no output or that is written already.
 *
 * @param number The number of the part, from 1.
 * @param writes The names of the data that the part writes.
 * @param writers The number of the part that writes each output. The outputs of this part are added.
 */
function checkPart(part: Instance,
                   number: number,
                   writes: readonly string[],
                   outputs: readonly string[],
                   writers: Map<string, number>,
                   accept: ValidationAcceptor): void {
    const assignment = part.attributes.find(attribute => attribute.definition?.ref?.name === 'writes');
    const node: AstNode = assignment?.value ?? part;
    for(const name of writes) {
        if(!outputs.includes(name)) {
            accept('error',
                   `${DOES_NOT_FIT} Part ${number} writes '${name}', which is no output of the optimisation space.`,
                   { node });
            continue;
        }

        const previous = writers.get(name);
        if(previous === undefined) {
            writers.set(name, number);
        } else {
            accept('error', `${DOES_NOT_FIT} '${name}' is written by part ${previous} and part ${number}.`, { node });
        }
    }
}

/**
 * @returns The names of the data of the goals, `undefined` if one of them links to nothing or without a problem.
 */
function outputsOf(problem: ProblemInstance | undefined): string[] | undefined {
    const names = problem?.optimisationSpace.map(goal => goal.data?.definition?.ref?.name);

    return names?.every(name => name !== undefined) ? names as string[] : undefined;
}

/**
 * @returns The names of the data that the part writes, `undefined` if one of them links to nothing.
 */
function outputsWrittenBy(part: Instance): string[] | undefined {
    const writes = new Settings(part).valueOf('writes');
    const names = writes !== undefined && isList(writes)
                  ? writes.map(data => isDataDescription(data) ? data.name : undefined)
                  : undefined;

    return names?.every(name => name !== undefined) ? names as string[] : undefined;
}

/**
 * @returns The problem that the function computes the goals of: the one that contains it, or the one of the
 *   algorithm that contains it.
 */
function problemOf(instance: Instance): ProblemInstance | undefined {
    for(let node: AstNode | undefined = instance; node !== undefined; node = node.$container) {
        if(isProblemInstance(node)) {
            return node;
        }

        if(isAlgorithmInstance(node)) {
            return node.problem?.ref;
        }
    }

    return undefined;
}
