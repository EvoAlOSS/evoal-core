import { AstUtils, type AstNode, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isApplyStatement,
    isArrayExpression,
    isCall,
    isForStatement,
    isInstance,
    isMachineLearningModule,
    isSplitWriteStatement,
    isValueRange,
    type ConcreteStep,
    type EvoalAstType,
    type Instance,
    type NamedVariable,
    type WriteStatement
} from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import { isNumberType, withoutOpenType, type EvoalType } from '../types/evoal-type.js';
import { typeOf, typeOfVariable } from '../types/type-inference.js';
import { EXECUTE } from './execute-checks.js';
import { Settings } from './settings.js';
import { valueNodeOf } from './types/step-data.js';

/**
 * The attributes of steps whose file names can contain variables, by the qualified names of the DL types. Java
 *   replaces the variables with `resolveFileName` in the class of each type, and the DL comments name the attributes.
 */
export const FILE_NAME_ATTRIBUTES: ReadonlyMap<string, string> = new Map([
    ['de.evoal.pipeline.io.csv-writer', 'filename'],
    ['de.evoal.pipeline.io.reader', 'filename'],
    ['de.evoal.pipeline.io.template', 'filename'],
    ['de.evoal.pipeline.io.writer', 'filename'],
    ['de.evoal.pipeline.optimisation.memory-model-reader', 'folder']
]);

/** The kinds of types whose values can never be a part of a file name. */
const UNUSABLE_KINDS: ReadonlySet<EvoalType['kind']> = new Set(['array', 'data', 'instance', 'step', 'void']);

/** The smallest number of digits of a whole number, as in `FileNameVariables` of Java. */
const DIGITS = /^[1-9][0-9]?$/;

/** A variable in a file name, e.g. `${i}` or `${i:2}`. */
const VARIABLE = /\$\{([^}]*)\}/g;

/** What is known about the variables of a place. */
interface Variables {
    /** The variables of the loops around the place, by their names. */
    readonly around: ReadonlyMap<string, NamedVariable>;

    /**
     * The names of the variables that the place can have from the loops around its calls, `undefined` for a place
     *   that nothing calls.
     */
    readonly ofCallers?: ReadonlySet<string>;
}

/**
 * Registers the checks of the variables in the file names of `write` (each file of a split) and of the steps inside
 *   `execute([...])`, also of each target of a step `'split-writer'`, with the language. A step of a named pipeline
 *   has no check, since its variables depend on the place that runs it.
 */
export function registerFileNameChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        ConcreteStep: checkStep,
        WriteStatement: checkStatement
    });
}

/** The type of the step that writes the files of its targets. */
const SPLIT_WRITER = 'de.evoal.pipeline.io.split-writer';

/**
 * Checks the file name of `write`, and each of a split.
 */
function checkStatement(statement: WriteStatement, accept: ValidationAcceptor): void {
    if(isApplyStatement(statement)) {
        for(const problem of problemsOf(statement.file, statement)) {
            accept('error', problem, { node: statement, property: 'file' });
        }

        return;
    }

    const targets = isSplitWriteStatement(statement) ? statement.targets : [];
    for(const target of targets) {
        for(const problem of problemsOf(target.file, statement)) {
            accept('error', problem, { node: target, property: 'file' });
        }
    }
}

/**
 * Checks the file name of a step that is written as an argument of `execute`.
 */
function checkStep(step: ConcreteStep, accept: ValidationAcceptor): void {
    const call = AstUtils.getContainerOfType(step, isCall);
    const definition = call?.function?.ref;
    const isExecuted = definition !== undefined && qualifiedNameOf(definition) === EXECUTE;
    const component = step.instance;
    const types = supertypesOf(component?.definition?.ref);
    const attribute = types.map(type => FILE_NAME_ATTRIBUTES.get(qualifiedNameOf(type) ?? ''))
                           .find(name => name !== undefined);
    const isSplitWriter = types.some(type => qualifiedNameOf(type) === SPLIT_WRITER);
    if(isExecuted && isSplitWriter && component !== undefined) {
        checkTargets(component, step, accept);
    }
    if(!isExecuted || attribute === undefined) {
        return;
    }

    const fileName = new Settings(component).valueOf(attribute);
    const node = valueNodeOf(component, attribute);
    if(typeof fileName !== 'string' || node === undefined) {
        return;
    }

    for(const problem of problemsOf(fileName, step)) {
        accept('error', problem, { node });
    }
}

/**
 * Checks the file name of each target of a step `'split-writer'` that is written as an argument of `execute`, e.g.
 *   `targets := ['split-target' { filename := "a-${i}.csv"; share := 0.8; }, ...];`.
 */
function checkTargets(component: Instance, step: ConcreteStep, accept: ValidationAcceptor): void {
    const targets = valueNodeOf(component, 'targets');
    const elements = isArrayExpression(targets) ? targets.values : [];
    for(const target of elements.filter(isInstance)) {
        const fileName = new Settings(target).valueOf('filename');
        const node = valueNodeOf(target, 'filename');
        if(typeof fileName !== 'string' || node === undefined) {
            continue;
        }

        for(const problem of problemsOf(fileName, step)) {
            accept('error', problem, { node });
        }
    }
}

/**
 * @param node The statement or the step with the file name.
 * @returns What is wrong with the variables of the file name, each problem once.
 */
function problemsOf(fileName: string | undefined, node: AstNode): ReadonlySet<string> {
    const problems = new Set<string>();
    const variables = variablesAround(node);
    for(const [, reference] of fileName?.matchAll(VARIABLE) ?? []) {
        const problem = problemOf(reference, variables);
        if(problem !== undefined) {
            problems.add(`The file name '${fileName}' ${problem}`);
        }
    }

    return problems;
}

/**
 * @param reference The text between the braces. A variable with this whole name comes first, since names can contain
 *   a colon.
 * @returns What is wrong with the variable, with the messages of Java. The value is only known during the run, so a
 *   negative number and a real number with a fraction have no message.
 */
function problemOf(reference: string, variables: Variables): string | undefined {
    const exactVariable = variables.around.get(reference);
    if(exactVariable !== undefined) {
        return unusableValueOf(reference, exactVariable);
    }
    if(variables.ofCallers?.has(reference)) {
        return undefined;
    }

    const colon = reference.lastIndexOf(':');
    const name = colon < 0 ? reference : reference.substring(0, colon);
    const variable = variables.around.get(name);
    if(variable === undefined && variables.ofCallers === undefined) {
        return `uses the variable '${name}', which has no value here. Only the variables of the loops around the `
               + 'statement can be used.';
    }

    if(colon < 0) {
        return undefined;
    }

    const digits = reference.substring(colon + 1);
    if(!DIGITS.test(digits)) {
        return `has a wrong number of digits in '\${${reference}}'. It has to be a whole number from 1 to 99, e.g. `
               + `'\${${name}:2}'.`;
    }

    if(variable === undefined) {
        return undefined;
    }

    const unusableValue = unusableValueOf(name, variable);
    if(unusableValue !== undefined) {
        return unusableValue;
    }

    const type = withoutOpenType(typeOfVariable(variable));
    const isNoNumber = type.kind !== 'unknown' && !isNumberType(type);

    return isNoNumber
           ? `needs a whole number that is not negative for '\${${reference}}', but '${name}' is no number.`
           : undefined;
}

/**
 * @returns What is wrong with the variable if its values can never be a part of a file name, e.g. data.
 */
function unusableValueOf(name: string, variable: NamedVariable): string | undefined {
    const loop = variable.$container;
    const range = isForStatement(loop) ? loop.range : undefined;
    // two arrays have no common type, so the values decide
    const isUnusable = isValueRange(range) && range.elements.length > 0
                       && range.elements.every(element => UNUSABLE_KINDS.has(typeOf(element).kind));

    return isUnusable ? `uses '${name}', which is no number, string, boolean or enum literal.` : undefined;
}

/**
 * @returns What is known about the variables of the node. The variable of an inner loop hides one of the same name.
 */
function variablesAround(node: AstNode): Variables {
    const variables = new Map<string, NamedVariable>();
    for(let container = node.$container; container !== undefined; container = container.$container) {
        const variable = isForStatement(container) ? container.var : undefined;
        const name = variable?.name;
        if(variable !== undefined && name !== undefined && !variables.has(name)) {
            variables.set(name, variable);
        }
    }

    return { around: variables, ofCallers: variablesOfCallers(node) };
}

/**
 * @returns The names of the variables of all loops of the module if the node is in `specify gof`, otherwise
 *   `undefined`. Java runs the section where `'gof-calculator'()` calls it, also with the variables of the loops
 *   around the call.
 */
function variablesOfCallers(node: AstNode): ReadonlySet<string> | undefined {
    const module = AstUtils.getContainerOfType(node, isMachineLearningModule);
    const isCalled = module?.gof !== undefined && AstUtils.hasContainerOfType(node, parent => parent === module.gof);
    if(!isCalled) {
        return undefined;
    }

    const names = AstUtils.streamAllContents(module)
                          .filter(isForStatement)
                          .map(loop => loop.var?.name)
                          .nonNullable();

    return new Set(names);
}
