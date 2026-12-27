import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import {
    isArrayExpression,
    isInstance,
    type AlgorithmInstance,
    type ClassDefinition,
    type EvoalAstType,
    type Expression,
    type Instance
} from '../generated/ast.js';
import { attributeExpressionOf } from '../interpreter/attribute-values.js';
import { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { isList, isNumber, toDouble, type Value } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { attributesOf, supertypesOf } from '../scope-provider.js';
import { CONSTRAINTS_MODULE } from './annotation-checker.js';
import { Settings } from './settings.js';
import { OPTIMISATION_MODULE } from './type-checker.js';

/** The annotation of the number of fitness components that a DL type needs. */
const REQUIRES_FITNESS_COMPONENTS = `${CONSTRAINTS_MODULE}.RequiresFitnessComponents`;

/** The attribute of an algorithm with the further steps of the fitness pipeline. */
const FITNESS_PIPELINE = 'fitness-pipeline';

/** The attribute of a constraint with its severity, which `@RequiresFitnessComponents` does not use. */
const SEVERITY = 'severity';

/** The base type of the steps that reduce the fitness to one component, as `Scalarisation` of Java. */
const SCALARISATION = `${OPTIMISATION_MODULE}.scalarisation`;

/** The step that keeps the fitness component of one objective and drops the others. */
const OBJECTIVE_SELECTION = `${OPTIMISATION_MODULE}.objective-selection`;

/**
 * The steps that reduce the fitness to one component, with their subtypes: the scalarisations and
 *   `'objective-selection'`. Every other step keeps the number of components, as `FitnessStep.layout` of Java.
 */
const REDUCING_STEPS: ReadonlySet<string> = new Set([SCALARISATION, OBJECTIVE_SELECTION]);

/**
 * The steps after which the fitness is no longer in the units of the objectives, with their subtypes, as the classes
 *   of Java that implement `ChangesUnits`: `scaling`, `'constraint-penalty'` and the scalarisations.
 */
const UNIT_CHANGES: ReadonlySet<string> = new Set([`${OPTIMISATION_MODULE}.scaling`,
                                                   `${OPTIMISATION_MODULE}.constraint-penalty`,
                                                   SCALARISATION]);

/**
 * The base type of the steps that need the fitness in the units of the objectives, as the classes of Java that
 *   implement `RequiresObjectiveUnits`: the surrogate adaptions.
 */
const SURROGATE_ADAPTION = 'de.evoal.surrogate.adaption.optimisation.surrogate-adaption';

/** What a step does with the units of the objectives: it changes them, needs them or keeps them. */
type UnitEffect = 'changes' | 'needs' | 'keeps';

/** The number of fitness components that an annotation `@RequiresFitnessComponents` asks for. */
interface Requirement {
    readonly minimum: number;

    /** The largest number, `undefined` for no limit. */
    readonly maximum?: number;
}

/**
 * Registers the check of `@RequiresFitnessComponents` with the language. Java checks the same when the run builds its
 *   fitness pipeline, before it creates the algorithm (`FitnessComponentRequirements`).
 */
export function registerFitnessComponentChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AlgorithmInstance: [checkFitnessComponents, checkStepOrder],
        ClassDefinition: checkSeverities
    });
}

/**
 * Reports each instance of the algorithm whose type, or a supertype, needs another number of fitness components than
 *   the fitness of the problem has (`@RequiresFitnessComponents`). The fitness has one component per goal of the
 *   problem, and a scalarisation or an `'objective-selection'` in the `'fitness-pipeline'` reduces it to one. The
 *   instances are the algorithm and every instance in its attributes, also in the DL defaults of attributes that an
 *   instance does not set, as Java's `RunLiterature.definitionsOf` collects their types. Nothing is checked if a step
 *   of the pipeline is only known during the run. The error is at the type of the instance, at the reference to a
 *   constant with the instance, or at the type of the instance that has a DL default with it. Java ignores the
 *   `severity` of the annotation, so the check does as well, and `checkSeverities` warns at a set one.
 */
function checkFitnessComponents(algorithm: AlgorithmInstance, accept: ValidationAcceptor): void {
    const problem = algorithm.problem?.ref;
    if(problem === undefined) {
        return;
    }

    const evaluator = new ConstantEvaluator();
    const components = componentsOf(algorithm, problem.optimisationSpace.length, evaluator);
    if(components === undefined) {
        return;
    }

    for(const instance of new Instances(evaluator).of(algorithm)) {
        const name = instance.definition?.ref?.name;
        for(const requirement of requirementsOf(instance)) {
            const message = violationOf(requirement, components);
            if(name !== undefined && message !== undefined) {
                accept('error', `'${name}' ${message}.`, { node: instance, property: 'definition' });
            }
        }
    }
}

/**
 * Warns at a `severity` that an annotation `@RequiresFitnessComponents` of the type sets: it has no effect, since the
 *   check always reports an error, as the check of the run does.
 */
function checkSeverities(type: ClassDefinition, accept: ValidationAcceptor): void {
    for(const annotation of type.constraints.filter(isRequirement)) {
        const severity = annotation.attributes.find(attribute => attribute.definition?.ref?.name === SEVERITY);
        if(severity !== undefined) {
            accept('warning',
                   `'${SEVERITY}' has no effect on @RequiresFitnessComponents, which always reports an error, as the `
                   + 'run does.',
                   { node: severity, property: 'definition' });
        }
    }
}

/**
 * Reports a `'fitness-pipeline'` whose order `FitnessPipeline` of Java rejects when the run builds it, with its
 *   messages: a scalarisation that is not the last step, and a surrogate adaption, which needs the units of the
 *   objectives, after a step that changes them (`scaling`, `'constraint-penalty'` or a scalarisation). The type of a
 *   step decides with its supertypes. A step of a plugin whose type extends none of these is left out: whether it is
 *   a scalarisation, changes the units or needs them only its class in the run tells. Where Java names a step by its
 *   configuration, the message names its DL type. As in Java, the order of the units is only checked if no
 *   scalarisation comes before the last step. Nothing is reported if a step is only known during the run or links to
 *   nothing. The error is at the value of the attribute.
 */
function checkStepOrder(algorithm: AlgorithmInstance, accept: ValidationAcceptor): void {
    const assignment = algorithm.attributes.find(attribute => attribute.definition?.ref?.name === FITNESS_PIPELINE);
    const steps = assignment?.value === undefined ? undefined : new ConstantEvaluator().evaluate(assignment.value);
    if(assignment === undefined || steps?.kind !== 'value' || !isList(steps.value)) {
        return;
    }

    const types = steps.value.map(step => isInstance(step) ? step.definition?.ref : undefined);
    const known = types.filter(type => type !== undefined);
    if(known.length < types.length) {
        return;
    }

    const lastIndex = known.length - 1;
    const isScalarisationBeforeLast = known.slice(0, lastIndex).some(type => isOfType(type, SCALARISATION));
    if(isScalarisationBeforeLast) {
        accept('error',
               "A scalarisation must be the last step of 'fitness-pipeline', and a pipeline has at most one: "
               + `${listOf(known)}.`,
               { node: assignment, property: 'value' });
        return;
    }

    const effects = known.map(unitEffectOf);
    const firstChange = effects.indexOf('changes');
    if(firstChange < 0) {
        return;
    }

    const misplaced = known.filter((_, index) => index > firstChange && effects[index] === 'needs');
    if(misplaced.length > 0) {
        accept('error',
               `The steps ${listOf(misplaced)} work in the units of the objectives and must run before `
               + `'${known[firstChange].name}', which changes the units.`,
               { node: assignment, property: 'value' });
    }
}

/**
 * @param goals The number of goals of the problem.
 * @returns The number of components of the fitness after the steps of the `'fitness-pipeline'`, `undefined` if a step
 *   is only known during the run or links to nothing.
 */
function componentsOf(algorithm: AlgorithmInstance, goals: number, evaluator: ConstantEvaluator): number | undefined {
    const pipeline = attributeExpressionOf(algorithm, FITNESS_PIPELINE);
    if(pipeline.kind !== 'value') {
        return undefined;
    }

    if(pipeline.value === undefined) {
        return goals;
    }

    const steps = evaluator.evaluate(pipeline.value);
    if(steps.kind !== 'value' || !isList(steps.value)) {
        return undefined;
    }

    let components = goals;
    for(const step of steps.value) {
        const type = isInstance(step) ? step.definition?.ref : undefined;
        if(type === undefined) {
            return undefined;
        }

        const isReducing = supertypesOf(type).some(supertype => REDUCING_STEPS.has(qualifiedNameOf(supertype) ?? ''));
        components = isReducing ? 1 : components;
    }

    return components;
}

/**
 * @returns The requirement as Java's message names it, e.g. `exactly 1`, `between 2 and 3` or `at least 2`.
 */
function describe({ minimum, maximum }: Requirement): string {
    if(maximum === undefined) {
        return `at least ${minimum}`;
    }

    return maximum === minimum ? `exactly ${minimum}` : `between ${minimum} and ${maximum}`;
}

/**
 * @returns Whether the type is the type of the name or extends it.
 */
function isOfType(type: ClassDefinition, name: string): boolean {
    return supertypesOf(type).some(supertype => qualifiedNameOf(supertype) === name);
}

/**
 * @returns Whether the annotation is `@RequiresFitnessComponents`.
 */
function isRequirement(annotation: Instance): boolean {
    const type = annotation.definition?.ref;

    return type !== undefined && qualifiedNameOf(type) === REQUIRES_FITNESS_COMPONENTS;
}

/**
 * @returns The DL types of the steps in quotes, as a list, e.g. `['weighted-sum', 'scaling']`.
 */
function listOf(types: readonly ClassDefinition[]): string {
    const names = types.map(type => `'${type.name}'`);

    return `[${names.join(', ')}]`;
}

/**
 * @returns The annotations `@RequiresFitnessComponents` of the type of the instance and of its supertypes, without
 *   those whose values are not known.
 */
function requirementsOf(instance: Instance): Requirement[] {
    return supertypesOf(instance.definition?.ref).flatMap(type => type.constraints)
                                                  .filter(isRequirement)
                                                  .map(toRequirement)
                                                  .filter(requirement => requirement !== undefined);
}

/**
 * @returns The numbers of the annotation, with the DL default of `minimum`, `undefined` if one of them is not known.
 */
function toRequirement(annotation: Instance): Requirement | undefined {
    const settings = new Settings(annotation);
    const minimum = wholeNumberOf(settings.valueOf('minimum'));
    const isMaximumSet = settings.expressionOf('maximum') !== undefined;
    const maximum = wholeNumberOf(settings.valueOf('maximum'));
    const isKnown = settings.isComplete() && minimum !== undefined && (!isMaximumSet || maximum !== undefined);

    return isKnown ? { minimum, maximum } : undefined;
}

/**
 * @returns What a step of the type does with the units of the objectives, `undefined` for a type that extends none of
 *   the steps of core or the surrogate adaptions.
 */
function unitEffectOf(type: ClassDefinition): UnitEffect | undefined {
    const names = supertypesOf(type).map(supertype => qualifiedNameOf(supertype) ?? '');
    if(names.some(name => UNIT_CHANGES.has(name))) {
        return 'changes';
    }

    if(names.includes(SURROGATE_ADAPTION)) {
        return 'needs';
    }

    return names.includes(OBJECTIVE_SELECTION) ? 'keeps' : undefined;
}

/**
 * @returns The message after the name of the type, without a full stop, as Java's, `undefined` if the number of
 *   components fits.
 */
function violationOf(requirement: Requirement, components: number): string | undefined {
    const { minimum, maximum } = requirement;
    const fits = components >= minimum && (maximum === undefined || components <= maximum);
    if(fits) {
        return undefined;
    }

    const needed = describe(requirement);
    const plural = needed.endsWith(' 1') ? '' : 's';
    const hint = components < minimum
                 ? "The problem needs more goals, or the 'fitness-pipeline' must not reduce them by a scalarisation"
                 : "A scalarisation in the 'fitness-pipeline' (e.g. 'weighted-sum') reduces the fitness to one "
                   + 'component';

    return `needs ${needed} fitness component${plural}, but the fitness of the problem has ${components}. ${hint}`;
}

/**
 * @returns The number cut to a whole number, as Java reads it, `undefined` for no number.
 */
function wholeNumberOf(value: Value | undefined): number | undefined {
    return value !== undefined && isNumber(value) ? Math.trunc(toDouble(value)) : undefined;
}

/**
 * Collects the instances of an algorithm: the algorithm and every instance in its attributes, with the DL defaults of
 *   attributes that an instance does not set, each once. Data is no instance and is not walked.
 */
class Instances {
    private readonly instances = new Set<Instance>();

    constructor(private readonly evaluator: ConstantEvaluator) {
    }

    of(algorithm: AlgorithmInstance): Set<Instance> {
        this.walkInstance(algorithm);

        return this.instances;
    }

    /**
     * Walks the instances of the value of an attribute. The elements of an array are walked one by one, so that an
     *   element that is only known during the run leaves the others.
     */
    private walkExpression(expression: Expression): void {
        if(isArrayExpression(expression)) {
            expression.values.forEach(value => this.walkExpression(value));

            return;
        }

        const evaluation = this.evaluator.evaluate(expression);
        if(evaluation.kind === 'value') {
            this.walkValue(evaluation.value);
        }
    }

    private walkInstance(instance: Instance): void {
        if(this.instances.has(instance)) {
            return;
        }

        this.instances.add(instance);
        const names = new Set(attributesOf(instance.definition?.ref).map(attribute => attribute.name));
        for(const name of names) {
            const expression = attributeExpressionOf(instance, name);
            if(expression.kind === 'value' && expression.value !== undefined) {
                this.walkExpression(expression.value);
            }
        }
    }

    private walkValue(value: Value): void {
        if(isInstance(value)) {
            this.walkInstance(value);
        } else if(isList(value)) {
            value.forEach(element => this.walkValue(element));
        }
    }
}
