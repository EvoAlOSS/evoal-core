import type { AstNode } from 'langium';

import {
    isArrayExpression,
    isDataDescription,
    isInstance,
    type DataDescription,
    type TypeDefinitionReference
} from '../../generated/ast.js';
import { representationOf } from '../annotations/representations.js';
import { Settings } from '../settings.js';
import type { TypeChecker } from '../type-checker.js';
import { valuesOf } from '../write-checks.js';
import { stepOf, valueNodeOf } from './step-data.js';
import { drawsLiterals, valuesPerSample } from './values-per-sample.js';

/** The name of the component for the messages. */
const COMPONENT = 'noise-data';

/**
 * A step with `'noise-data'` adds the i-th value of its distributions to the i-th read data and writes the sum into
 *   the i-th written data, as `NoiseData` of Java requires at its start: it reads as many distinct data as it writes,
 *   all of them real, its distributions give one value per written data and none draws the literals of an enum. The
 *   values per sample of a distribution of a plugin are unknown, then the count is left to Java.
 */
export const NOISE_DATA: TypeChecker = {
    type: 'de.evoal.pipeline.distributions.noise-data',
    check: (instance, accept) => {
        const step = stepOf(instance);
        if(step === undefined) {
            return;
        }

        const reads = distinctData(step.reads);
        const writes = distinctData(step.writes);
        if(reads !== undefined && writes !== undefined && reads.size !== writes.size) {
            accept('error',
                   `'${COMPONENT}' reads ${reads.size} data, but writes ${writes.size} data. It adds the i-th noise to `
                   + 'the i-th read data and writes the sum into the i-th written data.',
                   { node: instance, property: 'definition' });
        }

        const reported = new Set<DataDescription>();
        for(const reference of [...step.reads, ...step.writes]) {
            const data = reference.definition?.ref;
            if(!isDataDescription(data) || reported.has(data) || representationOf(data) === 'real') {
                continue;
            }

            reported.add(data);
            accept('error', `'${COMPONENT}' adds real numbers, but '${data.name}' is no real data.`,
                   { node: reference });
        }

        const node = valueNodeOf(instance, 'distributions');
        if(node === undefined) {
            return;
        }

        const distributions = valuesOf(new Settings(instance).valueOf('distributions')).filter(isInstance);
        const elements = isArrayExpression(node) && node.values.length === distributions.length ? node.values : [];
        distributions.forEach((distribution, index) => {
            if(drawsLiterals(distribution)) {
                const element: AstNode = elements[index] === distribution ? distribution : node;
                accept('error',
                       `'${COMPONENT}' adds numbers, so its distributions cannot draw the literals of an enum.`,
                       { node: element });
            }
        });

        const counts = distributions.map(valuesPerSample);
        const values = counts.reduce<number | undefined>((sum, count) => sum === undefined || count === undefined
                                                                         ? undefined
                                                                         : sum + count,
                                                         0);
        if(writes !== undefined && values !== undefined && values !== writes.size) {
            accept('error',
                   `'${COMPONENT}' writes ${writes.size} data, but its distributions give ${values} values per sample.`,
                   { node });
        }
    }
};

/**
 * @returns The distinct data of the references, `undefined` if one of them links to nothing: it can be the missing
 *   one, misspelled.
 */
function distinctData(references: readonly TypeDefinitionReference[]): ReadonlySet<DataDescription> | undefined {
    const data = references.map(reference => reference.definition?.ref);

    return data.every(isDataDescription) ? new Set(data) : undefined;
}
