import { isEnumLiteralDefinition, isInstance, type Instance } from '../../generated/ast.js';
import { qualifiedNameOf } from '../../names.js';
import { supertypesOf } from '../../scope-provider.js';
import { Settings } from '../settings.js';
import { valuesOf } from '../write-checks.js';

/** The module of the distributions. */
const DISTRIBUTIONS = 'de.evoal.pipeline.distributions';

/**
 * The attribute whose number of elements gives the values per sample, by the DL type that has it. A univariate
 *   distribution gives one value.
 */
const COUNTED_ATTRIBUTES: readonly (readonly [string, string])[] = [
    [`${DISTRIBUTIONS}.multivariate-normal-distribution`, 'means'],
    [`${DISTRIBUTIONS}.copula-distribution`, 'marginals'],
    [`${DISTRIBUTIONS}.uniform-point-set`, 'lower']
];

/**
 * @returns The number of values of each sample of the distribution, as `Distribution.dimension()` of Java gives it:
 *   one for a univariate distribution, the length of `means`, the number of `marginals` or the length of `lower`.
 *   `undefined` for a distribution of a plugin directly under `distribution` or a length that is only known during
 *   the run. The table `values-per-sample.txt` of the tests of generator.main pins it to Java.
 */
export function valuesPerSample(distribution: Instance): number | undefined {
    const types = new Set(supertypesOf(distribution.definition?.ref).map(qualifiedNameOf));
    if(types.has(`${DISTRIBUTIONS}.univariate-distribution`)) {
        return 1;
    }

    const attribute = COUNTED_ATTRIBUTES.find(([type]) => types.has(type))?.[1];
    const value = attribute === undefined ? undefined : new Settings(distribution).valueOf(attribute);

    return Array.isArray(value) ? value.length : undefined;
}

/**
 * @returns Whether the distribution draws the literals of an enum, as a `'categorical-distribution'` of literals
 *   does, also as a marginal of a `'copula-distribution'`.
 */
export function drawsLiterals(distribution: Instance): boolean {
    const settings = new Settings(distribution);
    const types = new Set(supertypesOf(distribution.definition?.ref).map(qualifiedNameOf));
    if(types.has(`${DISTRIBUTIONS}.copula-distribution`)) {
        return valuesOf(settings.valueOf('marginals')).filter(isInstance)
                                                       .some(drawsLiterals);
    }

    return types.has(`${DISTRIBUTIONS}.categorical-distribution`)
           && valuesOf(settings.valueOf('values')).some(isEnumLiteralDefinition);
}
