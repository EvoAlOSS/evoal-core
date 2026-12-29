import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import {
    isInstance,
    type AlgorithmInstance,
    type ArrayExpression,
    type ClassDefinition,
    type EvoalAstType,
    type Expression,
    type Instance,
    type ProblemInstance,
    type TargetGoal
} from '../generated/ast.js';
import type { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { textOfExpression } from '../interpreter/expression-text.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import { OPTIMISATION_MODULE } from './type-checker.js';

/** The type that the algorithm (`configure`) extends, from the module `de.evoal.core.base`. */
const CONFIGURATION = 'de.evoal.core.base.configuration';

/** The type that the data of a problem extends. */
const PROBLEM_DATA = 'problem-data';

/** The type that the function of a problem (`map with`) extends. */
const OPTIMISATION_FUNCTION = 'optimisation-function';

/** The type that the distance of a target goal (`with`) extends. */
const TARGET_DISTANCE = 'target-distance';

/** The type of the entries of `document := [...]`. */
const STATISTICS_WRITER = 'statistics-writer';

/** An entry of `document := [...]` of a run whose writer is known: an instance whose type links. */
export interface KnownRunWriter {
    readonly kind: 'writer';

    /** The entry as the list writes it, e.g. a reference to a constant. */
    readonly entry: Expression;

    /** The problem or the algorithm whose list has the entry. */
    readonly owner: ProblemInstance | AlgorithmInstance;

    /** The instance that the entry is or that its constant holds. */
    readonly writer: Instance;

    /** The type of the instance. */
    readonly type: ClassDefinition;
}

/**
 * An entry of `document := [...]` of a run whose writer is not known: its value is only known during the run, it links
 *   to nothing, its type links to nothing, or it is no instance (which `checkDocumentation` reports).
 */
export interface UnknownRunWriter {
    readonly kind: 'unknown';

    /** The entry as the list writes it. */
    readonly entry: Expression;

    /** The problem or the algorithm whose list has the entry. */
    readonly owner: ProblemInstance | AlgorithmInstance;
}

/** An entry of `document := [...]` of a run. */
export type RunWriter = KnownRunWriter | UnknownRunWriter;

/** The statistics writers of the run of an algorithm. */
export interface RunWriters {
    /** The problem that the algorithm configures, `undefined` if its name links to nothing. */
    readonly problem: ProblemInstance | undefined;

    /** The entries of the list of the problem, then those of the list of the algorithm, in the order of the lists. */
    readonly entries: readonly RunWriter[];
}

/**
 * Registers the checks of the function, the data and the statistics writers of a problem, of the distances of its
 *   target goals and of the type and the statistics writers of an algorithm with the language. Java checks the same
 *   when it transforms the optimisation module at the start of a run (`OptimisationModelTransformer`,
 *   `ModelTransformer.checkConfiguredBy`).
 *
 * @param evaluator Computes the entries of the statistics writers.
 */
export function registerProblemChecks(services: LangiumCoreServices, evaluator: ConstantEvaluator): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AlgorithmInstance: [
            checkAlgorithmType,
            (algorithm, accept) => checkAlgorithmDocumentation(algorithm, evaluator, accept)
        ],
        ProblemInstance: [
            checkOptimisationFunction,
            checkProblemData,
            (problem, accept) => checkProblemDocumentation(problem, evaluator, accept)
        ],
        TargetGoal: checkTargetDistance
    });
}

/**
 * Reports each entry of the statistics writers of the algorithm that is no statistics writer.
 */
function checkAlgorithmDocumentation(algorithm: AlgorithmInstance,
                                     evaluator: ConstantEvaluator,
                                     accept: ValidationAcceptor): void {
    const name = algorithm.definition?.ref?.name;
    const owner = name === undefined ? 'the algorithm' : `the algorithm '${name}'`;
    checkDocumentation(algorithm.documentation, owner, evaluator, accept);
}

/**
 * Reports an algorithm (`configure`) whose type does not extend `configuration`. Java creates the algorithm as an
 *   object of its type and fails with a `ClassCastException` if the object is no `Configuration`.
 */
function checkAlgorithmType(algorithm: AlgorithmInstance, accept: ValidationAcceptor): void {
    const type = algorithm.definition?.ref;
    // a type that links to nothing has an error already
    if(type === undefined || extendsQualifiedType(type, CONFIGURATION)) {
        return;
    }

    const problem = algorithm.problem?.ref?.name;
    const owner = problem === undefined ? 'The algorithm' : `The algorithm for problem '${problem}'`;
    accept('error',
           `${owner} has the type '${type.name}', which does not extend 'configuration'.`,
           { node: algorithm, property: 'definition' });
}

/**
 * Reports a function of the problem (`map with`) whose type does not extend `'optimisation-function'`.
 */
function checkOptimisationFunction(problem: ProblemInstance, accept: ValidationAcceptor): void {
    const owner = `The optimisation function of problem '${problem.name}'`;
    checkType(problem.optimisationFunction, owner, OPTIMISATION_FUNCTION, accept);
}

/**
 * Reports a distance of a target goal (`with`) whose type does not extend `'target-distance'`.
 */
function checkTargetDistance(goal: TargetGoal, accept: ValidationAcceptor): void {
    const data = goal.data?.definition?.ref?.name;
    const owner = data === undefined ? 'The distance of the target' : `The distance of the target of '${data}'`;
    checkType(goal.distance, owner, TARGET_DISTANCE, accept);
}

/**
 * Reports an instance whose type does not extend the type.
 *
 * @param owner What the instance is, for the message, e.g. `The data of problem 'sphere'`.
 * @param name The name of a type of the module of the optimisation, e.g. `problem-data`.
 */
function checkType(instance: Instance | undefined,
                   owner: string,
                   name: string,
                   accept: ValidationAcceptor): void {
    const type = instance?.definition?.ref;
    // a type that links to nothing has an error already
    if(instance === undefined || type === undefined || extendsType(type, name)) {
        return;
    }

    accept('error',
           `${owner} has the type '${type.name}', which does not extend '${name}'.`,
           { node: instance, property: 'definition' });
}

/**
 * Reports data of the problem (`given`) whose type does not extend `'problem-data'`.
 */
function checkProblemData(problem: ProblemInstance, accept: ValidationAcceptor): void {
    checkType(problem.problemData, `The data of problem '${problem.name}'`, PROBLEM_DATA, accept);
}

/**
 * Reports each entry of the statistics writers of the problem that is no statistics writer.
 */
function checkProblemDocumentation(problem: ProblemInstance,
                                   evaluator: ConstantEvaluator,
                                   accept: ValidationAcceptor): void {
    checkDocumentation(problem.documentation, `problem '${problem.name}'`, evaluator, accept);
}

/**
 * Reports each entry of `document := [...]` that is no instance of a type that extends `'statistics-writer'`. An entry
 *   can be a constant with one writer, but not one with a list.
 *
 * @param owner The problem or the algorithm, for the messages, e.g. `problem 'sphere'`.
 */
function checkDocumentation(documentation: ArrayExpression | undefined,
                            owner: string,
                            evaluator: ConstantEvaluator,
                            accept: ValidationAcceptor): void {
    const start = `The documentation of ${owner} may only contain statistics writers, but`;
    for(const entry of documentation?.values ?? []) {
        const evaluation = evaluator.evaluate(entry);
        if(evaluation.kind === 'notComputable' && evaluation.isIncomplete) {
            // a name that links to nothing has an error already
            continue;
        }

        const writer = evaluation.kind === 'value' ? evaluation.value : undefined;
        if(writer === undefined || !isInstance(writer)) {
            accept('error', `${start} contains '${textOfExpression(entry)}'.`, { node: entry });
            continue;
        }

        const type = writer.definition?.ref;
        // a type that links to nothing has an error already
        if(type !== undefined && !extendsType(type, STATISTICS_WRITER)) {
            accept('error', `${start} '${type.name}' does not extend '${STATISTICS_WRITER}'.`,
                   { node: writer, property: 'definition' });
        }
    }
}

/**
 * @param name The name of a type of the module of the optimisation, e.g. `problem-data`.
 * @returns Whether the type is that type or inherits from it.
 */
function extendsType(type: ClassDefinition, name: string): boolean {
    return extendsQualifiedType(type, `${OPTIMISATION_MODULE}.${name}`);
}

/**
 * @param qualifiedName The qualified name of a type, e.g. `de.evoal.core.base.configuration`.
 * @returns Whether the type is that type or inherits from it.
 */
export function extendsQualifiedType(type: ClassDefinition, qualifiedName: string): boolean {
    return supertypesOf(type).some(supertype => qualifiedNameOf(supertype) === qualifiedName);
}

/**
 * @param owner The problem or the algorithm whose list has the entry.
 * @returns The entry with its writer, if it is known.
 */
function runWriterOf(entry: Expression,
                     owner: ProblemInstance | AlgorithmInstance,
                     evaluator: ConstantEvaluator): RunWriter {
    const evaluation = evaluator.evaluate(entry);
    const writer = evaluation.kind === 'value' && isInstance(evaluation.value) ? evaluation.value : undefined;
    const type = writer?.definition?.ref;

    return writer === undefined || type === undefined
           ? { kind: 'unknown', entry, owner }
           : { kind: 'writer', entry, owner, writer, type };
}

/**
 * Collects the statistics writers of the run of the algorithm, as the run starts them (`OptimisationModelTransformer`
 *   of Java): those of `document := [...]` of the problem that the algorithm configures, possibly in another file, then
 *   those of the algorithm. The problem of the module does not count if the algorithm configures another one. An entry
 *   whose writer is not known is part of the result, so that the caller decides what it means.
 *
 * @param evaluator Computes the entries, e.g. a reference to a constant with a writer.
 */
export function writersOfRun(algorithm: AlgorithmInstance, evaluator: ConstantEvaluator): RunWriters {
    const problem = algorithm.problem?.ref;
    const problemWriters = problem === undefined ? [] : writersOf(problem, evaluator);
    const algorithmWriters = writersOf(algorithm, evaluator);

    return { problem, entries: [...problemWriters, ...algorithmWriters] };
}

/**
 * @returns The entries of `document := [...]` of the problem or of the algorithm with their writers.
 */
function writersOf(owner: ProblemInstance | AlgorithmInstance, evaluator: ConstantEvaluator): RunWriter[] {
    const entries = owner.documentation?.values ?? [];

    return entries.map(entry => runWriterOf(entry, owner, evaluator));
}
