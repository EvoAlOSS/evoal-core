import type { AstNode } from 'langium';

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
