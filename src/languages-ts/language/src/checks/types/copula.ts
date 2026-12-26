import { isInstance, type Instance } from '../../generated/ast.js';
import type { Value } from '../../interpreter/values.js';
import { qualifiedNameOf } from '../../names.js';
import { supertypesOf } from '../../scope-provider.js';
import { Settings } from '../settings.js';
import type { TypeChecker } from '../type-checker.js';
import { valueNodeOf } from './step-data.js';

/** The module of the distributions. */
const DISTRIBUTIONS = 'de.evoal.pipeline.distributions';

/**
 * A `'copula-distribution'` with a `'gaussian-copula'` cannot take the points of a `'sobol-sequence'` with
 *   `'no-randomisation'`: their first point is the origin, whose normal scores are infinite, and `GaussianCopula` of
 *   Java stops the run at the first sample. Other point sets with a coordinate 0 or 1 are known only during the run,
 *   Java reports them.
 */
export const COPULA_DISTRIBUTION: TypeChecker = {
    type: `${DISTRIBUTIONS}.copula-distribution`,
    check: (instance, accept) => {
        const settings = new Settings(instance);
        const points = settings.valueOf('points');
        if(!isOfType(settings.valueOf('copula'), 'gaussian-copula')
           || !isOfType(points, 'sobol-sequence')
           || !isOfType(new Settings(points).valueOf('randomisation'), 'no-randomisation')) {
            return;
        }

        const node = valueNodeOf(instance, 'points');
        accept('error',
               "A 'gaussian-copula' cannot take the points of a 'sobol-sequence' with 'no-randomisation': the first "
               + "point is the origin, whose normal scores are infinite, and the run would stop at the first sample. "
               + "Use 'random-shift'.",
               node === undefined ? { node: instance, property: 'definition' } : { node });
    }
};

/**
 * @returns Whether the value is an instance of the DL type of the distributions with the name or of a subtype.
 */
function isOfType(value: Value | undefined, name: string): value is Instance {
    return isInstance(value)
           && supertypesOf(value.definition?.ref).map(qualifiedNameOf)
                                                 .includes(`${DISTRIBUTIONS}.${name}`);
}
