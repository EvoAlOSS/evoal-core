import { checkModelFile } from '../model-file-checks.js';
import { SURROGATE_OPTIMISATION_MODULE, type TypeChecker } from '../type-checker.js';

/**
 * The name of the `'model-file'` of the function `surrogate` has an extension, which names the format of the model.
 */
export const SURROGATE: TypeChecker = {
    type: `${SURROGATE_OPTIMISATION_MODULE}.surrogate`,
    check: checkModelFile
};
