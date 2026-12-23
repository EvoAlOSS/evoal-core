import { AstUtils, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isConstantDefinition,
    isValueDefinitionReference,
    type ConstantDefinition,
    type EvoalAstType,
    type RealLiteral,
    type TargetGoal,
    type WriteStatement
} from '../generated/ast.js';
import type { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { textOfExpression } from '../interpreter/expression-text.js';
import { valueOfRealLiteral } from '../interpreter/number-literals.js';
import { SI_PREFIXES } from '../interpreter/si-prefixes.js';
import { fitsInt, isNumber, LARGEST_INT, textOfReal, textOfValue, toDouble } from '../interpreter/values.js';
import type { TypeChecks } from '../types/type-checks.js';
import { statementText } from './write-checks.js';

/**
 * Registers the checks of constants, and of numbers that a run reads once, before it uses them, with the language.
 *
 * @param evaluator Computes the numbers.
 * @param typeChecks Decides whether a number has an error of its type already.
 */
export function registerConstantChecks(services: LangiumCoreServices,
                                       evaluator: ConstantEvaluator,
                                       typeChecks: TypeChecks): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        ConstantDefinition: checkConstantIsAcyclic,
        RealLiteral: checkRealSize,
        TargetGoal: (goal, accept) => checkTarget(goal, evaluator, typeChecks, accept),
        WriteStatement: (statement, accept) => checkNumberOfSamples(statement, evaluator, accept)
    });
}

/**
 * Reports a constant that uses itself, directly or through other constants, with the shortest way back to it. A
 *   constant that only uses one of a cycle has no error, as the subtype of a type that inherits from itself.
 */
function checkConstantIsAcyclic(constant: ConstantDefinition, accept: ValidationAcceptor): void {
    const cycle = cycleOf(constant);
    if(cycle.length > 0) {
        const names = cycle.map(({ name }) => name)
                           .join(', ');
        accept('error', `The constant '${constant.name}' uses itself: ${names}.`, { node: constant, property: 'name' });
    }
}

/**
 * Reports a negative number of samples, with the message of Java. The check of the types reports a number that is no
 *   `integer`.
 */
function checkNumberOfSamples(statement: WriteStatement,
                              evaluator: ConstantEvaluator,
                              accept: ValidationAcceptor): void {
    const count = statement.count;
    const evaluation = evaluator.evaluateAsInt(count);
    if(count === undefined || evaluation.kind !== 'value' || !isNumber(evaluation.value)) {
        return;
    }

    const isNegative = fitsInt(evaluation.value) && toDouble(evaluation.value) < 0;
    if(isNegative) {
        const value = textOfValue(evaluation.value);
        accept('error',
               `The number of samples of ${statementText(statement)} has to be a whole number from 0 to `
               + `${LARGEST_INT}, but it is '${value}'.`,
               { node: count });
    }
}

/**
 * Reports a real number that is beyond the range of a `double` of Java, with its SI prefix.
 */
function checkRealSize(literal: RealLiteral, accept: ValidationAcceptor): void {
    const hasKnownPrefix = literal.prefix === undefined || SI_PREFIXES.has(literal.prefix);
    const isTooLarge = valueOfRealLiteral(literal).kind !== 'value';
    if(hasKnownPrefix && isTooLarge) {
        const text = textOfExpression(literal);
        const largest = textOfReal(Number.MAX_VALUE);
        accept('error', `The number ${text} is too large. The largest real is ${largest}.`, { node: literal });
    }
}

/**
 * Reports a target that is no finite number, with the message of Java. A target with a mistake in its types or with
 *   a name that links to nothing has an error already.
 */
function checkTarget(goal: TargetGoal,
                     evaluator: ConstantEvaluator,
                     typeChecks: TypeChecks,
                     accept: ValidationAcceptor): void {
    const target = goal.value;
    const data = goal.data?.definition?.ref;
    if(target === undefined || data === undefined || !typeChecks.isWellTyped(target)) {
        return;
    }

    const evaluation = evaluator.evaluate(target);
    const isIncomplete = evaluation.kind === 'notComputable' && evaluation.isIncomplete;
    const isFinite = evaluation.kind === 'value' && isNumber(evaluation.value)
                     && Number.isFinite(toDouble(evaluation.value));
    if(!isIncomplete && !isFinite) {
        const text = textOfExpression(target);
        accept('error', `The target of '${data.name}' cannot be used: '${text}' is no finite number.`,
               { node: target });
    }
}

/**
 * @returns The constants that the value of the constant refers to.
 */
function constantsIn(constant: ConstantDefinition): ConstantDefinition[] {
    const value = constant.value;
    if(value === undefined) {
        return [];
    }

    return AstUtils.streamAst(value)
                   .filter(isValueDefinitionReference)
                   .map(reference => reference.definition?.ref)
                   .filter(isConstantDefinition)
                   .toArray();
}

/**
 * @returns The shortest way from the constant over the ones that it uses back to it, with the constant at both ends,
 *   e.g. `b`, `c`, `b`. It is empty if the constant does not use itself.
 */
function cycleOf(constant: ConstantDefinition): readonly ConstantDefinition[] {
    const visited = new Set<ConstantDefinition>();
    const pending: (readonly ConstantDefinition[])[] = [[constant]];
    for(const way of pending) {
        for(const used of constantsIn(way.at(-1)!)) {
            if(used === constant) {
                return [...way, used];
            }

            if(!visited.has(used)) {
                visited.add(used);
                pending.push([...way, used]);
            }
        }
    }

    return [];
}
