import { AstUtils, type AstNode } from 'langium';

import {
    isConstantDefinition,
    isValueDefinitionReference,
    type Expression,
    type Instance
} from '../generated/ast.js';
import { attributesOf } from '../scope-provider.js';
import { computed, incomplete, type Computed, type NotComputable } from './evaluation.js';
import { defaultInPlace, holdsInstances } from './placed-values.js';

/**
 * Finds the expression of an attribute of an instance: the one that the instance assigns, or the DL default. The
 *   type of the instance may declare an inherited attribute again, so the name decides. The instances of a default are
 *   those of the instance (see {@link defaultInPlace}).
 *
 * @returns The expression, `undefined` if the attribute has neither a value nor a default. The result is incomplete
 *   if the instance does not set the attribute, but has one whose name links to nothing: it can be this one,
 *   misspelled, so the default says nothing. It is also incomplete if the default contains itself.
 */
export function attributeExpressionOf(instance: Instance,
                                      name: string | undefined): Computed<Expression | undefined> | NotComputable {
    const assignment = instance.attributes.find(attribute => attribute.definition?.ref?.name === name);
    if(assignment !== undefined) {
        return assignment.value === undefined
               ? incomplete(`the attribute '${name}' has no value`)
               : computed(assignment.value);
    }

    const unresolved = instance.attributes.find(attribute => attribute.definition?.ref === undefined);
    if(unresolved !== undefined) {
        return incomplete(`the attribute ${unresolved.definition?.$refText} links to nothing`);
    }

    const definition = attributesOf(instance.definition?.ref).find(attribute => attribute.name === name);
    if(definition?.initialisation === undefined || !holdsInstances(definition.type)) {
        return computed(definition?.initialisation);
    }

    const placed = defaultInPlace(definition, instance);

    return placed === undefined
           ? incomplete(`the default of the attribute '${name}' contains itself`)
           : computed(placed.expression);
}

/**
 * Finds what a part of a file uses, e.g. the data that it names. It walks into the value of each constant that the node
 *   refers to, also through other constants, as `Constants.contentsOf` of Java.
 *
 * @param isLeftOut Whether a node and its contents are left out.
 * @returns The node and its contents in the order of the file, each reference to a constant followed by the value of
 *   the constant and its contents. A constant that uses itself is not followed again in its own value.
 */
export function contentsOf(node: AstNode, isLeftOut: (node: AstNode) => boolean): AstNode[] {
    const contents: AstNode[] = [];
    const entered = new Set<AstNode>();
    const add = (current: AstNode) => {
        if(isLeftOut(current)) {
            return;
        }

        contents.push(current);
        AstUtils.streamContents(current).forEach(add);

        const definition = isValueDefinitionReference(current) ? current.definition?.ref : undefined;
        const isEntered = isConstantDefinition(definition) && !entered.has(definition);
        if(isEntered && definition.value !== undefined) {
            entered.add(definition);
            add(definition.value);
            entered.delete(definition);
        }
    };
    add(node);

    return contents;
}

/**
 * @returns The expression that is written for the value: the one of the constant that a reference leads to, also
 *   through other constants, or the expression itself. A constant that uses itself has none.
 */
export function writtenValueOf(expression: Expression | undefined): Expression | undefined {
    const visited = new Set<AstNode>();
    let current = expression;
    while(isValueDefinitionReference(current)) {
        const constant = current.definition?.ref;
        if(!isConstantDefinition(constant)) {
            return current;
        }

        if(visited.has(constant)) {
            return undefined;
        }

        visited.add(constant);
        current = constant.value;
    }

    return current;
}
