import type { TypeChecker } from '../type-checker.js';
import { checkStepData, stepOf } from './step-data.js';

/** The attributes that name the data for the numbers of a candidate. */
const POSITIONS = ['iteration', 'individual', 'repetition', 'target'];

/**
 * A step with a `'memory-model-reader'` writes data, among them the data that its attributes name for the numbers of
 *   a candidate, and each of them is different data, as `MemoryModelSource` of Java requires at its start.
 */
export const MEMORY_MODEL_READER: TypeChecker = {
    type: 'de.evoal.pipeline.optimisation.memory-model-reader',
    check: (instance, accept) => {
        const writesNothing = stepOf(instance)?.writes.length === 0;
        if(writesNothing) {
            accept('error',
                   "'memory-model-reader' writes the data that it reads from the memory model. Add writes [...] to the "
                   + 'step.',
                   { node: instance, property: 'definition' });
            return;
        }

        checkStepData(instance, 'memory-model-reader', POSITIONS, 'writes', accept);
    }
};
