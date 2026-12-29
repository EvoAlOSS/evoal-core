import { CstUtils, isLeafCstNode, type AstNode, type CstNode, type LeafCstNode } from 'langium';

import { isArrayExpression, type ArrayExpression, type Instance, type ProblemInstance } from '../generated/ast.js';
import type { Override } from './override-text.js';
import { findElement, type Target, type TargetProblem, type TargetSearch } from './targets.js';

/** A part of the text that a splice inserts. */
export interface InsertedPart {
    readonly text: string;

    /** Where the part starts in the text of the override, `undefined` for text that the splice writes itself. */
    readonly overrideOffset?: number;
}

/** A change of the text of the configuration file. */
export interface Splice {
    /** Where the change starts in the text before it. */
    readonly offset: number;

    /** How many characters it removes there. */
    readonly removed: number;

    /** What it inserts there. */
    readonly parts: readonly InsertedPart[];
}

/** The grammar rule with which the expression of an override is parsed alone. */
export type ExpressionRule = 'ExpressionRule' | 'InstanceLiteralRule' | 'ArrayRule';

/**
 * @returns The grammar rule of the expression of an override with `:=` or `+=` at the target: `+=` appends an element
 *   of an array, `:=` sets the value of the place, an array for `document`.
 */
export function ruleOfExpression(override: Override, target: Target): ExpressionRule {
    if(override.operator === '+=') {
        return 'ExpressionRule';
    }

    switch(target.kind) {
        case 'value': return target.rule === 'DocumentationRule' ? 'ArrayRule' : target.rule;
        case 'missingAttribute': return 'ExpressionRule';
        case 'missingFeature': return target.feature === 'documentation' ? 'ArrayRule' : 'InstanceLiteralRule';
    }
}

/**
 * Plans the change of the text of the configuration file:
 *
 * - `:=` replaces the text of the value, for `document` the array from `[` to `]`. On an attribute that the instance
 *   does not set, it inserts `'<name>' := <expression>;` after the last attribute or after the `{`. A missing `document`
 *   is inserted directly before the `}` of its block, a missing `given` after the last goal.
 * - `+=` inserts `, <expression>` after the last element of an array literal, or the expression after the `[` of an
 *   empty one. On an attribute that the instance does not set, it inserts `'<name>' := [<expression>];` if the attribute
 *   has no default or the default `[]`, on a missing `document` `document := [<expression>];`.
 * - `-=` removes the element that the filters select together with the comma after it, or the comma before it if it
 *   is the last element. Removing the only element leaves `[]`.
 *
 * @param expression The parts of the expression of `:=` and `+=` as it is spliced, e.g. with a line break after a line
 *   comment, none for `-=`.
 * @returns The splice, or the problem at the column of the last step of the path.
 */
export function spliceOf(override: Override,
                         target: Target,
                         expression: readonly InsertedPart[]): Splice | TargetProblem {
    switch(override.operator) {
        case ':=': return assignment(target, expression);
        case '+=': return appending(override, target, expression);
        case '-=': return removal(override, target);
    }
}

/**
 * @returns The splice of `+=`.
 */
function appending(override: Override, target: Target, expression: readonly InsertedPart[]): Splice | TargetProblem {
    switch(target.kind) {
        case 'value':
            if(!isArrayExpression(target.node)) {
                return problem(override, "'+=' appends to an array that the file writes as a literal, but the value is "
                                         + "no array literal: set the whole array with ':='");
            }

            return appendingTo(target.node, expression);
        case 'missingAttribute': {
            const initialisation = target.attribute.initialisation;
            const isEmptyDefault = isArrayExpression(initialisation) && initialisation.values.length === 0;
            if(initialisation !== undefined && !isEmptyDefault) {
                return problem(override, `the instance does not set '${target.attribute.name}', whose DL default is not `
                                         + `empty: set it with ':=' instead`);
            }

            return insertedAttribute(target.instance, target.attribute.name, [text('['), ...expression, text(']')]);
        }
        case 'missingFeature':
            if(target.feature === 'problemData') {
                return problem(override, "'given' holds one instance: set it with ':='");
            }

            return insertedDocumentation(target.holder, [text('['), ...expression, text(']')]);
    }
}

/**
 * @returns The splice that appends the expression to the array literal: `, <expression>` directly after the last
 *   element, or the expression directly after the `[` of an empty array. `+=` and the code actions use it.
 */
export function appendingTo(array: ArrayExpression, expression: readonly InsertedPart[]): Splice {
    const last = array.values[array.values.length - 1];
    if(last?.$cstNode !== undefined) {
        return { offset: endOf(last.$cstNode), removed: 0, parts: [text(', '), ...expression] };
    }

    const opening = leafOf(array.$cstNode!, '[', 'first')!;

    return { offset: endOf(opening), removed: 0, parts: expression };
}

/**
 * @returns The splice of `:=`.
 */
function assignment(target: Target, expression: readonly InsertedPart[]): Splice {
    switch(target.kind) {
        case 'value': {
            const cst = target.node.$cstNode!;
            if(target.rule !== 'DocumentationRule') {
                return { offset: cst.offset, removed: cst.length, parts: expression };
            }

            const opening = leafOf(cst, '[', 'first')!;
            const closing = leafOf(cst, ']', 'last')!;

            return { offset: opening.offset, removed: endOf(closing) - opening.offset, parts: expression };
        }
        case 'missingAttribute':
            return insertedAttribute(target.instance, target.attribute.name, expression);
        case 'missingFeature':
            if(target.feature === 'documentation') {
                return insertedDocumentation(target.holder, expression);
            }

            return insertedGiven(target.holder as ProblemInstance, expression);
    }
}

/**
 * @returns The offset after the node.
 */
function endOf(node: CstNode): number {
    return node.offset + node.length;
}

/**
 * @param value The parts of the value, e.g. the expression in brackets.
 * @returns The splice that inserts the attribute after the last attribute of the instance, or after its `{`. Not
 *   before the `}`, since a `configure` block can end with `document := […];`.
 */
function insertedAttribute(instance: Instance, name: string | undefined, value: readonly InsertedPart[]): Splice {
    const last = instance.attributes[instance.attributes.length - 1];
    const after = last?.$cstNode ?? leafOf(instance.$cstNode!, '{', 'first')!;
    const quotedName = `'${name}'`;

    return { offset: endOf(after), removed: 0, parts: [text(` ${quotedName} := `), ...value, text(';')] };
}

/**
 * @param block The problem or the algorithm, which has no `document` yet.
 * @returns The splice that inserts `document := <value>; ` directly before the `}` of the block. `:=` and `+=` on a
 *   missing `document` and the code actions use it.
 */
export function insertedDocumentation(block: AstNode, value: readonly InsertedPart[]): Splice {
    const closing = leafOf(block.$cstNode!, '}', 'last')!;

    return { offset: closing.offset, removed: 0, parts: [text('document := '), ...value, text('; ')] };
}

/**
 * @returns The splice that inserts `given <instance>` after the last goal of the problem.
 */
function insertedGiven(problem: ProblemInstance, expression: readonly InsertedPart[]): Splice {
    const lastGoal = problem.optimisationSpace[problem.optimisationSpace.length - 1];

    return { offset: endOf(lastGoal.$cstNode!), removed: 0, parts: [text(' given '), ...expression] };
}

/**
 * @returns The first or the last leaf with the text below the node, not a comment, e.g. the `[` of an array.
 */
export function leafOf(node: CstNode, leafText: string, which: 'first' | 'last'): LeafCstNode | undefined {
    const leaves = CstUtils.streamCst(node)
                           .filter(isLeafCstNode)
                           .filter(leaf => !leaf.hidden && leaf.text === leafText)
                           .toArray();

    return which === 'first' ? leaves[0] : leaves[leaves.length - 1];
}

/**
 * @returns The problem at the last step of the path of the override.
 */
function problem(override: Override, reason: string): TargetProblem {
    const path = override.text.substring(override.pathOffset, override.pathEnd);

    return { kind: 'problem', offset: override.lastStep, message: `The path "${path}" selects a place where ${reason}.` };
}

/**
 * @returns The splice of `-=`.
 */
function removal(override: Override, target: Target): Splice | TargetProblem {
    if(target.kind === 'missingFeature') {
        return problem(override, "the block has no 'document', so no element matches");
    }

    if(target.kind === 'missingAttribute') {
        const initialisation = target.attribute.initialisation;
        const isEmptyDefault = isArrayExpression(initialisation) && initialisation.values.length === 0;
        const reason = initialisation === undefined || isEmptyDefault
                       ? `the instance does not set '${target.attribute.name}', so no element matches`
                       : `the instance does not set '${target.attribute.name}', whose elements are those of the DL `
                         + "default: set it with ':=' instead";

        return problem(override, reason);
    }

    if(!isArrayExpression(target.node)) {
        return problem(override, "'-=' removes from an array that the file writes as a literal, but the value is no "
                                 + "array literal: set the whole array with ':='");
    }

    const element = findElement(override, target.node, target.type);

    return element.kind === 'problem' ? element : removalOf(target.node, element);
}

/**
 * @returns The splice that removes the element with a comma next to it, or everything between the brackets for the
 *   only element.
 */
function removalOf(array: ArrayExpression, found: Extract<TargetSearch, { kind: 'target' }>): Splice {
    const element = (found.target as Extract<Target, { kind: 'value' }>).node;
    const index = array.values.indexOf(element as ArrayExpression['values'][number]);
    const count = array.values.length;
    const cst = element.$cstNode!;
    if(count === 1) {
        const opening = endOf(leafOf(array.$cstNode!, '[', 'first')!);
        const closing = leafOf(array.$cstNode!, ']', 'last')!.offset;

        return { offset: opening, removed: closing - opening, parts: [] };
    }

    if(index < count - 1) {
        const next = array.values[index + 1].$cstNode!;

        return { offset: cst.offset, removed: next.offset - cst.offset, parts: [] };
    }

    const previous = array.values[index - 1].$cstNode!;

    return { offset: endOf(previous), removed: endOf(cst) - endOf(previous), parts: [] };
}

/**
 * @returns Text that the splice writes itself.
 */
function text(written: string): InsertedPart {
    return { text: written };
}
