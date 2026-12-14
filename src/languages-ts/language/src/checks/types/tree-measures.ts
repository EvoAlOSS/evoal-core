import { isDataDescription, isStructuredDataDescription } from '../../generated/ast.js';
import { Settings } from '../settings.js';
import type { TypeChecker } from '../type-checker.js';
import { checkStepData, valueNodeOf } from './step-data.js';

/**
 * A step with `'tree-measures'` reads structured data with the model and writes the size and the depth into different
 *   data, as `TreeMeasures` of Java requires at its start. That one of both is set is a `@MultiVariateConstraint` in
 *   the DL.
 */
export const TREE_MEASURES: TypeChecker = {
    type: 'de.evoal.pipeline.optimisation.tree-measures',
    check: (instance, accept) => {
        const model = new Settings(instance).valueOf('model');
        const node = valueNodeOf(instance, 'model');
        if(node !== undefined && isDataDescription(model) && !isStructuredDataDescription(model)) {
            accept('error',
                   `The 'model' of 'tree-measures' has to be structured data, but '${model.name}' is not.`,
                   { node });
        } else {
            // data that is not structured needs no advice to read it
            checkStepData(instance, 'tree-measures', ['model'], 'reads', accept);
        }

        checkStepData(instance, 'tree-measures', ['size', 'depth'], 'writes', accept);
    }
};
