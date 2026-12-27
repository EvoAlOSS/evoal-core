import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import {
    isDataDescription,
    isInstance,
    isMaximiseGoal,
    isTargetGoal,
    type AlgorithmInstance,
    type EvoalAstType,
    type Instance,
    type OptimisationGoal,
    type ProblemInstance
} from '../../generated/ast.js';
import { isList, type Value } from '../../interpreter/values.js';
import { qualifiedNameOf } from '../../names.js';
import { supertypesOf } from '../../scope-provider.js';
import { Settings } from '../settings.js';
import { OPTIMISATION_MODULE, SURROGATE_OPTIMISATION_MODULE } from '../type-checker.js';

/** The base type of the fitness steps that adapt the prediction of a surrogate. */
const SURROGATE_ADAPTION_TYPE = 'de.evoal.surrogate.adaption.optimisation.surrogate-adaption';

/** The adaption by the width of the prediction interval, which adapts a target goal only with `distance`. */
const PREDICTION_INTERVAL = 'de.evoal.surrogate.adaption.interval.optimisation.prediction-interval';

/** The base type of the density adaptions, whose value where p = 0 is the best fitness of a maximise goal. */
const DENSITY = 'de.evoal.surrogate.adaption.density.optimisation.density';

/** The absolute distance of a target goal. */
const ABSOLUTE_DISTANCE = `${OPTIMISATION_MODULE}.distance`;

/** The only function between the optimisation function and the surrogate that the adaptions support. */
const PROBLEM_FUNCTION = `${OPTIMISATION_MODULE}.problem-function`;

/** The function with a model trained beforehand, which the adaptions look for. */
const SURROGATE = `${SURROGATE_OPTIMISATION_MODULE}.surrogate`;

/** A function that adds noise to the objectives of another function. */
const NOISY_FUNCTION = `${OPTIMISATION_MODULE}.noisy-function`;

/** A function whose parts compute the objectives with other functions. */
const MIXED_FUNCTION = `${OPTIMISATION_MODULE}.mixed-function`;

/** The step that keeps the fitness component of one objective and drops the others. */
const OBJECTIVE_SELECTION = `${OPTIMISATION_MODULE}.objective-selection`;

/**
 * The functions of core that are no surrogate and wrap no other function, as their classes in Java, with their
 *   subtypes. A function of a type that extends none of them and none of the functions above is one of a plugin,
 *   whose class may wrap a surrogate.
 */
const FUNCTIONS_WITHOUT_SURROGATE: ReadonlySet<string> = new Set([
    `${OPTIMISATION_MODULE}.model-measures`,
    `${OPTIMISATION_MODULE}.random-fitness`,
    `${OPTIMISATION_MODULE}.search-space-distance`,
    `${OPTIMISATION_MODULE}.unknown-function`,
    'de.evoal.optimisation.gp.genetic-programming.symbolic-regression-fitness',
    'de.evoal.pipeline.optimisation.benchmark-function'
]);

/**
 * Where the search for the surrogate ends: at a surrogate, with the functions from the optimisation function to it,
 *   both included, at no surrogate, or at a function that only the run knows.
 */
type Search = { readonly kind: 'found'; readonly path: readonly Instance[] }
              | { readonly kind: 'none' }
              | { readonly kind: 'unknown' };

/** The end of a search that reaches no surrogate. */
const NONE: Search = { kind: 'none' };

/** The end of a search at a function that only the run knows. */
const UNKNOWN: Search = { kind: 'unknown' };

/** The goals of all objectives reach the step. */
const ALL_OBJECTIVES = 'all';

/** The objectives whose goals reach a step: all of them, or the names of those that the steps before it keep. */
type Objectives = typeof ALL_OBJECTIVES | ReadonlySet<string>;

/**
 * Registers the check of the surrogate adaptions in the `'fitness-pipeline'` of an algorithm with the language.
 */
export function registerSurrogateAdaptionChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ AlgorithmInstance: checkSurrogateAdaptions });
}

/**
 * Checks each surrogate adaption in the `'fitness-pipeline'` of the algorithm, also one in a constant: it finds the
 *   surrogate as the optimisation function or as the function of a `'problem-function'`, with no `'noisy-function'`
 *   or `'mixed-function'` on the way, and `'prediction-interval'` adapts a target goal only with the distance
 *   `distance`, as `AdaptionStep` and `PredictionIntervalStep` of Java require at the start of a run, with their
 *   messages. A density adaption that adapts a maximise goal gets a warning. After an `'objective-selection'` only the
 *   goal of its objective reaches the step. What only the run knows is not reported: a function or a distance whose
 *   type links to nothing, a function of a plugin, a function that the call of a DL function gives, an
 *   `'output-space'` that is not known, and the goals of a step after a step of another type, which can change them.
 *   The message is at the type of the step, or at the reference to the constant with the step.
 */
function checkSurrogateAdaptions(algorithm: AlgorithmInstance, accept: ValidationAcceptor): void {
    const settings = new Settings(algorithm);
    const steps = settings.valueOf('fitness-pipeline');
    const evaluated = settings.valueOf('optimisation-function');
    if(steps === undefined || !isList(steps) || !isInstance(evaluated)) {
        return;
    }

    const problem = algorithm.problem?.ref;
    for(const [position, step] of steps.entries()) {
        if(isInstance(step) && isSurrogateAdaption(step)) {
            checkStep(step, steps.slice(0, position), evaluated, problem, accept);
        }
    }
}

/**
 * Checks one surrogate adaption of the `'fitness-pipeline'`, see {@link checkSurrogateAdaptions}.
 *
 * @param previousSteps The steps of the pipeline before the step.
 * @param evaluated The optimisation function of the algorithm.
 * @param problem The problem of the algorithm.
 */
function checkStep(step: Instance,
                   previousSteps: readonly Value[],
                   evaluated: Instance,
                   problem: ProblemInstance | undefined,
                   accept: ValidationAcceptor): void {
    const search = pathToSurrogate(evaluated, problem);
    if(search.kind === 'none') {
        const type = typeNameOf(evaluated);
        accept('error',
               "The surrogate adaption needs a 'surrogate' as optimisation function or as the function of a "
               + `'problem-function', but the optimisation function ${type} has none.`,
               { node: step, property: 'definition' });
        return;
    }

    if(search.kind === 'unknown') {
        return;
    }

    const wrappers = search.path.slice(0, -1);
    const unsupported = wrappers.find(wrapper => !isOfType(wrapper, PROBLEM_FUNCTION));
    if(unsupported !== undefined) {
        const type = typeNameOf(unsupported);
        accept('error',
               `The surrogate adaption does not support a 'surrogate' inside ${type} yet. Use the 'surrogate' as `
               + "optimisation function or as the function of a 'problem-function'.",
               { node: step, property: 'definition' });
        return;
    }

    const objectives = objectivesAfter(previousSteps);
    const surrogate = search.path[search.path.length - 1];
    const goals = objectives === undefined ? undefined : adaptedGoalsOf(surrogate, problem, objectives);
    if(goals === undefined) {
        return;
    }

    if(isOfType(step, PREDICTION_INTERVAL)) {
        checkDistances(step, goals, accept);
    }

    if(isOfType(step, DENSITY)) {
        checkMaximiseGoals(step, goals, accept);
    }
}

/**
 * The goals that a step adapts: those among the outputs of the surrogate, which its `'output-space'` names, that reach
 *   the step.
 *
 * @param problem The problem of the algorithm.
 * @param objectives The objectives whose goals reach the step, see {@link objectivesAfter}.
 * @returns The goals in the order of the problem, `undefined` if the problem or an output is not known.
 */
function adaptedGoalsOf(surrogate: Instance,
                        problem: ProblemInstance | undefined,
                        objectives: Objectives): OptimisationGoal[] | undefined {
    const outputs = new Settings(surrogate).valueOf('output-space');
    const names = outputs !== undefined && isList(outputs)
                  ? outputs.map(output => isDataDescription(output) ? output.name : undefined)
                  : [undefined];
    if(problem === undefined || names.includes(undefined)) {
        return undefined;
    }

    return problem.optimisationSpace.filter(goal => {
        const objective = objectiveOf(goal);
        const reaches = objective !== undefined && (objectives === ALL_OBJECTIVES || objectives.has(objective));

        return reaches && names.includes(objective);
    });
}

/**
 * Warns at each maximise goal that a density adaption adapts: far from the training data p is 0, and with a positive
 *   exponent the adapted value is then +inf, the best fitness of a maximise goal. #288 revises the formula.
 *
 * @param goals The goals that the step adapts.
 */
function checkMaximiseGoals(step: Instance, goals: readonly OptimisationGoal[], accept: ValidationAcceptor): void {
    for(const goal of goals.filter(isMaximiseGoal)) {
        accept('warning',
               `'${step.definition?.ref?.name}' adapts the maximise goal of '${objectiveOf(goal)}', for which its `
               + 'effect is inverted: far from the training data p is 0, and with a positive exponent the adapted '
               + 'value is then infinite, the best fitness of a maximise goal, which draws the search away from the '
               + 'data. #288 revises the formula.',
               { node: step, property: 'definition' });
    }
}

/**
 * Reports each target goal that `'prediction-interval'` adapts and whose distance is not `distance`, with the message
 *   of `PredictionIntervalStep` of Java. Java stops at the first such goal.
 *
 * @param goals The goals that the step adapts.
 */
function checkDistances(step: Instance, goals: readonly OptimisationGoal[], accept: ValidationAcceptor): void {
    for(const goal of goals.filter(isTargetGoal)) {
        const distance = goal.distance?.definition?.ref;
        if(distance === undefined || qualifiedNameOf(distance) === ABSOLUTE_DISTANCE) {
            continue;
        }

        accept('error',
               `'prediction-interval' adapts the target goal of '${objectiveOf(goal)}' only with the distance `
               + `'distance', but it has '${distance.name}'. The width of the interval has the unit of the output, `
               + 'like the absolute distance from the target, but not like a squared or a relative distance.',
               { node: step, property: 'definition' });
    }
}

/**
 * @returns Whether the type of the instance is the type of the name or extends it.
 */
function isOfType(instance: Instance, name: string): boolean {
    return supertypesOf(instance.definition?.ref).some(type => qualifiedNameOf(type) === name);
}

/**
 * @returns Whether the step is a surrogate adaption, which keeps the goals of the fitness for the steps after it.
 */
function isSurrogateAdaption(step: Value): boolean {
    return isInstance(step) && isOfType(step, SURROGATE_ADAPTION_TYPE);
}

/**
 * @returns The name of the objective of the goal, `undefined` if it links to nothing.
 */
function objectiveOf(goal: OptimisationGoal): string | undefined {
    return goal.data?.definition?.ref?.name;
}

/**
 * Follows the goals of the fitness through the steps before a step, as their `layout` does in Java: a surrogate
 *   adaption keeps all goals, and an `'objective-selection'` keeps only the goal of its objective.
 *
 * @returns The objectives whose goals reach the step after the steps, `undefined` if a step can change the goals in a
 *   way that only the run knows, e.g. a step of another type or an objective that links to nothing.
 */
function objectivesAfter(steps: readonly Value[]): Objectives | undefined {
    let objectives: Objectives = ALL_OBJECTIVES;
    for(const step of steps) {
        if(isSurrogateAdaption(step)) {
            continue;
        }

        if(!isInstance(step) || !isOfType(step, OBJECTIVE_SELECTION)) {
            return undefined;
        }

        const selected = new Settings(step).valueOf('objective');
        const name = isDataDescription(selected) ? selected.name : undefined;
        if(name === undefined) {
            return undefined;
        }

        const isKept: boolean = objectives === ALL_OBJECTIVES || objectives.has(name);
        objectives = isKept ? new Set([name]) : new Set();
    }

    return objectives;
}

/**
 * Searches the surrogate behind an optimisation function as `AdaptionStep.surrogateOf` of Java: the function itself,
 *   or the first surrogate among the functions that a function wraps, depth first in their order. The type of a
 *   function decides with its supertypes, as Java decides by the class: a subtype of `surrogate` is a surrogate, and a
 *   subtype of a function that wraps others wraps the same functions. A function of core that is no surrogate and
 *   wraps no other function reaches no surrogate, and only the run knows whether a function of a plugin does.
 *
 * @param problem The problem of the search, `undefined` inside the function of the problem itself.
 */
function pathToSurrogate(evaluated: Value | undefined, problem: ProblemInstance | undefined): Search {
    const type = isInstance(evaluated) ? evaluated.definition?.ref : undefined;
    if(type === undefined || !isInstance(evaluated)) {
        return UNKNOWN;
    }

    const settings = new Settings(evaluated);
    if(isOfType(evaluated, SURROGATE)) {
        return { kind: 'found', path: [evaluated] };
    }

    if(isOfType(evaluated, PROBLEM_FUNCTION)) {
        const functionOfProblem = problem?.optimisationFunction;

        return pathThrough(evaluated, [functionOfProblem], undefined);
    }

    if(isOfType(evaluated, NOISY_FUNCTION)) {
        const noisyFunction = settings.valueOf('function');

        return pathThrough(evaluated, [noisyFunction], problem);
    }

    if(isOfType(evaluated, MIXED_FUNCTION)) {
        const parts = settings.valueOf('parts');
        const known = parts !== undefined && isList(parts) ? parts : [undefined];
        const functions = known.map(functionOfPart);

        return pathThrough(evaluated, functions, problem);
    }

    const names = supertypesOf(type).map(supertype => qualifiedNameOf(supertype) ?? '');
    const isOfCore = names.some(name => FUNCTIONS_WITHOUT_SURROGATE.has(name));

    return isOfCore ? NONE : UNKNOWN;
}

/**
 * @returns The function of a part of a `'mixed-function'`, `undefined` if only the run knows it, also if the name of
 *   an attribute of the part links to nothing.
 */
function functionOfPart(part: Value | undefined): Value | undefined {
    const settings = isInstance(part) ? new Settings(part) : undefined;

    return settings?.isComplete() ? settings.valueOf('function') : undefined;
}

/**
 * @param wrapper A function that wraps others.
 * @param delegates The functions that it wraps, in their order.
 * @returns The search through the first delegate that reaches a surrogate, or unknown at the first delegate before it
 *   that only the run knows.
 */
function pathThrough(wrapper: Instance,
                     delegates: ReadonlyArray<Value | undefined>,
                     problem: ProblemInstance | undefined): Search {
    for(const delegate of delegates) {
        const search = pathToSurrogate(delegate, problem);
        if(search.kind === 'found') {
            return { kind: 'found', path: [wrapper, ...search.path] };
        }

        if(search.kind === 'unknown') {
            return UNKNOWN;
        }
    }

    return NONE;
}

/**
 * @returns The DL type of the function in quotes, as `AdaptionStep.typeNameOf` of Java names it.
 */
function typeNameOf(evaluated: Instance): string {
    return `'${evaluated.definition?.ref?.name}'`;
}
