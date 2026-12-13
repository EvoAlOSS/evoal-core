import {
    isAlgorithmInstance,
    isEnumLiteralDefinition,
    isInstance,
    type Instance,
    type ProblemInstance
} from '../../generated/ast.js';
import { isList, type Value } from '../../interpreter/values.js';
import { qualifiedNameOf } from '../../names.js';
import { Settings } from '../settings.js';
import { OPTIMISATION_MODULE, type TypeChecker } from '../type-checker.js';

/** What an evaluation counts as, a literal of `'evaluation-source'` apart from `none`. */
type Source = 'real' | 'surrogate';

/** The start of both messages. */
const NEVER_STOPS = 'No stopping criterion can stop this search:';

/**
 * An algorithm whose evaluations are only predictions of a surrogate model, or count as nothing, needs a criterion
 *   that can stop it. An `'evaluation-budget'` counts the real evaluations by default, so it never runs out then.
 */
export const ALGORITHM: TypeChecker = {
    type: `${OPTIMISATION_MODULE}.algorithm`,
    check: (instance, accept) => {
        const settings = new Settings(instance);
        const criteria = settings.valueOf('stopping-criteria');
        const isMissing = criteria === undefined || !isList(criteria) || criteria.length === 0;
        if(isMissing || !isAlgorithmInstance(instance)) {
            return;
        }

        const sources = sourcesOf(settings.valueOf('optimisation-function'), instance.problem?.ref);
        const hasEnd = sources.has('real') || criteria.some(criterion => canStop(criterion, sources));
        if(hasEnd) {
            return;
        }

        const reason = sources.has('surrogate')
                       ? "it evaluates only predictions of a surrogate model, which its budget does not count. Set "
                         + "'counted-evaluations' to 'evaluation-count.surrogate', or add another criterion."
                       : 'its evaluations are not counted, so its budget never runs out. Add another criterion, '
                         + "e.g. 'iteration-count'.";
        const assignment = instance.attributes.find(({ definition }) => definition?.ref?.name === 'stopping-criteria');
        accept('warning', `${NEVER_STOPS} ${reason}`, { node: assignment ?? instance, property: 'definition' });
    }
};

/**
 * @param sources What the evaluations of the search count as.
 * @returns Whether the criterion can be satisfied during the search. Only a budget and combinations of budgets are
 *   known not to be, any other criterion counts as able to stop.
 */
function canStop(criterion: Value, sources: ReadonlySet<Source>): boolean {
    if(!isInstance(criterion)) {
        return true;
    }

    const settings = new Settings(criterion);
    const isCombination = isOfType(criterion, 'all-of') || isOfType(criterion, 'any-of');
    if(isCombination) {
        const criteria = settings.valueOf('criteria');
        if(criteria === undefined || !isList(criteria)) {
            return true;
        }

        return isOfType(criterion, 'all-of')
               ? criteria.every(combined => canStop(combined, sources))
               : criteria.some(combined => canStop(combined, sources));
    }

    return !isOfType(criterion, 'evaluation-budget') || isCounted(settings.valueOf('counted-evaluations'), sources);
}

/**
 * @param counted The literal of `'evaluation-count'` in a budget.
 * @returns Whether the budget counts one of the sources.
 */
function isCounted(counted: Value | undefined, sources: ReadonlySet<Source>): boolean {
    const name = isEnumLiteralDefinition(counted) ? counted.name : undefined;
    switch(name) {
        case 'all': return sources.size > 0;
        case 'real':
        case 'surrogate': return sources.has(name);
        default: return true;
    }
}

/**
 * @returns Whether the type of the instance is the one of the name in the optimisation module, not a subtype, which
 *   can behave in another way.
 */
function isOfType(instance: Instance, name: string): boolean {
    const type = instance.definition?.ref;

    return type !== undefined && qualifiedNameOf(type) === `${OPTIMISATION_MODULE}.${name}`;
}

/**
 * @param problem The problem of the search, `undefined` inside the function of the problem itself.
 * @returns What an evaluation of the function counts as, as `EvaluationSource.of` of Java. A function that is not
 *   known counts as a real one.
 */
function sourcesOf(evaluated: Value | undefined, problem: ProblemInstance | undefined): ReadonlySet<Source> {
    if(!isInstance(evaluated)) {
        return new Set(['real']);
    }

    const type = evaluated.definition?.ref;
    const settings = new Settings(evaluated);
    switch(type === undefined ? undefined : qualifiedNameOf(type)) {
        case 'de.evoal.surrogate.optimisation.surrogate':
            return new Set(['surrogate']);
        case `${OPTIMISATION_MODULE}.noisy-function`:
            return sourcesOf(settings.valueOf('function'), problem);
        case `${OPTIMISATION_MODULE}.problem-function`:
            return sourcesOf(problem?.optimisationFunction, undefined);
        case `${OPTIMISATION_MODULE}.mixed-function`: {
            const parts = settings.valueOf('parts');
            const known = parts !== undefined && isList(parts) ? parts : [undefined];

            return new Set(known.flatMap(part => [...sourcesOfPart(part, problem)]));
        }
        default:
            return new Set(['real']);
    }
}

/**
 * @returns What an evaluation of the part of a `'mixed-function'` counts as: its `'counted-as'`, or without it the
 *   sources of its function. A part with a name that links to nothing counts as a real one.
 */
function sourcesOfPart(part: Value | undefined, problem: ProblemInstance | undefined): ReadonlySet<Source> {
    if(!isInstance(part)) {
        return new Set(['real']);
    }

    const settings = new Settings(part);
    if(!settings.isComplete()) {
        return new Set(['real']);
    }

    const isStated = settings.expressionOf('counted-as') !== undefined;
    if(!isStated) {
        return sourcesOf(settings.valueOf('function'), problem);
    }

    const countedAs = settings.valueOf('counted-as');
    const name = isEnumLiteralDefinition(countedAs) ? countedAs.name : 'real';

    return new Set(name === 'none' ? [] : [name as Source]);
}
