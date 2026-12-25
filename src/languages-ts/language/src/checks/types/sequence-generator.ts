import type { AstNode } from 'langium';

import {
    isArrayExpression,
    isDataDescription,
    isInstance,
    isTypeDefinitionReference,
    type DataDescription,
    type Instance
} from '../../generated/ast.js';
import { contentsOf } from '../../interpreter/attribute-values.js';
import { Settings } from '../settings.js';
import type { TypeChecker } from '../type-checker.js';
import { valuesOf } from '../write-checks.js';
import { checkPlacedData, stepOf, valueNodeOf, type PlacedData } from './step-data.js';

/** The name of the component for the messages. */
const COMPONENT = 'sequence-generator';

/**
 * A step with `'sequence-generator'` has exactly one sequence for every data that it writes, and the `variable` of
 *   every sequence is written by the step, as `SequenceGenerator` of Java requires at its start. Data counts as
 *   distinct, as in Java's `Space`, so `writes [y, y]` needs one sequence of `y`. The `'expression'` of a sequence can
 *   only name the data of the sequences of the same step, since Java knows only their values when it evaluates it.
 *   `variable` is an attribute of `'sequence-provider'`, so the sequences of a plugin are checked as well.
 */
export const SEQUENCE_GENERATOR: TypeChecker = {
    type: 'de.evoal.pipeline.sequences.sequence-generator',
    check: (instance, accept) => {
        const step = stepOf(instance);
        const node = valueNodeOf(instance, 'sequences');
        if(step === undefined || node === undefined) {
            return;
        }

        const sequences = valuesOf(new Settings(instance).valueOf('sequences')).filter(isInstance);
        const elements = isArrayExpression(node) && node.values.length === sequences.length ? node.values : undefined;
        const nodeOf = (index: number, attribute: string): AstNode => {
            const sequence = sequences[index];
            const isInPlace = sequence !== undefined && elements?.[index] === sequence;

            return (isInPlace ? valueNodeOf(sequence, attribute) ?? sequence : undefined) ?? node;
        };
        const places: PlacedData[] = sequences.map((sequence, index) => ({
            place: `sequence ${index + 1}`,
            data: new Settings(sequence).valueOf('variable'),
            node: nodeOf(index, 'variable')
        }));
        checkPlacedData(instance, COMPONENT, places, 'writes', accept);

        const variables = places.map(({ data }) => data);
        // a variable that is missing or links to nothing can be the missing one
        if(!variables.every(isDataDescription)) {
            return;
        }

        const sequenced = new Set(variables.map(({ name }) => name));
        const reported = new Set<string>();
        for(const reference of step.writes) {
            const name = reference.definition?.ref?.name;
            if(name === undefined || sequenced.has(name) || reported.has(name)) {
                continue;
            }

            reported.add(name);
            accept('error',
                   `The written data '${name}' has no sequence in '${COMPONENT}'. Add a sequence whose 'variable' is `
                   + `'${name}'.`,
                   { node: reference });
        }

        sequences.forEach((sequence, index) => {
            for(const data of dataOfExpression(sequence)) {
                if(!sequenced.has(data.name)) {
                    accept('error',
                           `The 'expression' of sequence ${index + 1} names the data '${data.name}', which no `
                           + `sequence of '${COMPONENT}' writes. An expression only knows the values of the sequences `
                           + 'of its step.',
                           { node: nodeOf(index, 'expression') });
                }
            }
        });
    }
};

/**
 * @returns The data that the `'expression'` of the sequence names, also through constants, each once.
 */
function dataOfExpression(sequence: Instance): Set<DataDescription> {
    const expression = new Settings(sequence).expressionOf('expression');
    if(expression === undefined) {
        return new Set();
    }

    const data = contentsOf(expression, () => false).filter(isTypeDefinitionReference)
                                                     .map(reference => reference.definition?.ref)
                                                     .filter(isDataDescription);

    return new Set(data);
}
