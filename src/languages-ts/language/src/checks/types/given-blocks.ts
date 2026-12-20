import { isDataDescription } from '../../generated/ast.js';
import { Settings } from '../settings.js';
import { SURROGATE_PIPELINE_MODULE, type TypeChecker } from '../type-checker.js';
import { taskFeaturesOf } from './learning-task-features.js';
import { valueNodeOf } from './step-data.js';

/**
 * The feature of `'given-blocks'` is no feature of the learning task, in `assessing with` and in a call of
 *   `'resample'`.
 */
export const GIVEN_BLOCKS: TypeChecker = {
    type: `${SURROGATE_PIPELINE_MODULE}.given-blocks`,
    check: (instance, accept) => {
        const features = taskFeaturesOf(instance);
        const feature = new Settings(instance).valueOf('feature');
        const node = valueNodeOf(instance, 'feature');
        if(features === undefined || !isDataDescription(feature) || node === undefined) {
            return;
        }

        if(features.inputs.has(feature) || features.outputs.has(feature)) {
            accept('error',
                   `The feature '${feature.name}' of 'given-blocks' is a feature of the learning task, but the blocks `
                   + 'need a feature of their own. Name other data of the training files.',
                   { node });
        }
    }
};
